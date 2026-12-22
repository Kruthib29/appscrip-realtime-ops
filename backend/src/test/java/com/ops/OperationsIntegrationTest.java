package com.ops;

import com.ops.model.*;
import com.ops.repository.*;
import com.ops.service.RuleEvaluationService;
import com.ops.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import java.time.Instant;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.*;

@SpringBootTest(properties = "ops.offline-check-delay-ms=3600000")
@AutoConfigureMockMvc
class OperationsIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired DeviceRepository devices;
    @Autowired DeviceEventRepository events;
    @Autowired IncidentRepository incidents;
    @Autowired RuleRepository rules;
    @Autowired RuleEvaluationLogRepository evaluations;
    @Autowired NotificationOutboxRepository outbox;
    @Autowired IngestionErrorLogRepository errors;
    @Autowired RuleEvaluationService evaluation;
    @Autowired NotificationService notifications;

    @Test void batchDeduplicatesAndEvaluatesOutOfOrderEvents() throws Exception {
        Instant now = Instant.now().truncatedTo(java.time.temporal.ChronoUnit.MICROS);
        String body = """
            [{"eventId":"test-hot-1","deviceId":"test-device","eventType":"READING",
              "deviceTimestamp":"%s","payload":{"temperature":90}},
             {"eventId":"test-hot-1","deviceId":"test-device","eventType":"READING",
              "deviceTimestamp":"%s","payload":{"temperature":90}},
             {"eventId":"test-hot-2","deviceId":"test-device","eventType":"READING",
              "deviceTimestamp":"%s","payload":{"temperature":85}}]
            """.formatted(now, now, now.minusSeconds(10));
        mvc.perform(post("/api/v1/events/batch").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk()).andExpect(jsonPath("$.acceptedCount").value(2))
            .andExpect(jsonPath("$.duplicateCount").value(1));
        long deadline = System.nanoTime() + 10_000_000_000L;
        while (System.nanoTime() < deadline) {
            if (events.findAll().stream().filter(e -> e.getEventId().startsWith("test-hot-"))
                    .filter(e -> e.getProcessingStatus() == ProcessingStatus.PROCESSED).count() == 2) break;
            Thread.sleep(50);
        }
        assertThat(events.findAll()).filteredOn(e -> e.getEventId().startsWith("test-hot-"))
            .hasSize(2).allMatch(e -> e.getProcessingStatus() == ProcessingStatus.PROCESSED);
        assertThat(devices.findById("test-device").orElseThrow().getLastSeenAt()).isEqualTo(now);
        List<Incident> matches = incidents.findAll().stream()
            .filter(i -> i.getDeviceId().equals("test-device")).toList();
        assertThat(matches).hasSize(1);
        assertThat(matches.get(0).getOccurrenceCount()).isEqualTo(2);
        assertThat(outbox.findAll()).filteredOn(n -> n.getIncidentId().equals(matches.get(0).getId()))
            .hasSize(1);
        assertThat(evaluations.findAll()).filteredOn(e -> "test-hot-1".equals(e.getEventId()))
            .hasSize(2);
    }

    @Test void invalidRequestsAreLogged() throws Exception {
        long before = errors.count();
        mvc.perform(post("/api/v1/events/batch").contentType(MediaType.APPLICATION_JSON)
            .content("[{broken")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/events/batch").contentType(MediaType.APPLICATION_JSON)
            .content("[{}]")).andExpect(status().isBadRequest());
        assertThat(errors.count()).isEqualTo(before + 2);
    }

    @Test void offlineCheckCreatesIncidentAndSeedsExist() {
        assertThat(rules.findByEnabledTrue()).extracting(Rule::getName)
            .contains("High Temperature Alert", "Device Offline Alert");
        Device device = new Device();
        device.setDeviceId("offline-test"); device.setName("Offline test");
        device.setStatus(DeviceStatus.ONLINE); device.setLastSeenAt(Instant.now().minusSeconds(60));
        devices.saveAndFlush(device);
        evaluation.checkOffline(device.getDeviceId());
        assertThat(devices.findById(device.getDeviceId()).orElseThrow().getStatus())
            .isEqualTo(DeviceStatus.OFFLINE);
        assertThat(incidents.findAll()).filteredOn(i -> i.getDeviceId().equals(device.getDeviceId()))
            .hasSize(1);
    }

    @Test void notificationRetriesAndRecovers() throws Exception {
        NotificationOutbox item = new NotificationOutbox();
        item.setIncidentId(123L); item.setChannel("TEST"); item.setPayload("{}");
        item.setStatus(OutboxStatus.PENDING); item.setNextRetryAt(Instant.now().plusSeconds(60));
        item = outbox.saveAndFlush(item);
        Long id = item.getId();
        try {
            mvc.perform(post("/api/v1/admin/notifications/simulate-failure").param("fail", "true"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fail").value(true));
            mvc.perform(get("/api/v1/admin/notifications/simulate-failure"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fail").value(true));
            item.setNextRetryAt(Instant.now().minusSeconds(1)); outbox.saveAndFlush(item);
            Instant before = Instant.now();
            notifications.deliver(id);
            item = outbox.findById(id).orElseThrow();
            assertThat(item.getStatus()).isEqualTo(OutboxStatus.FAILED);
            assertThat(item.getRetryCount()).isEqualTo(1);
            assertThat(item.getNextRetryAt()).isAfterOrEqualTo(before.plusSeconds(9));
            mvc.perform(post("/api/v1/admin/notifications/simulate-failure").param("fail", "false"))
                .andExpect(status().isOk());
            item.setNextRetryAt(Instant.now().minusSeconds(1)); outbox.saveAndFlush(item);
            notifications.deliver(id);
            assertThat(outbox.findById(id).orElseThrow().getStatus()).isEqualTo(OutboxStatus.SENT);
        } finally {
            notifications.setSimulateFailure(false);
            outbox.deleteById(id);
        }
    }

    @Test void managementAndDashboard() throws Exception {
        String body = """
            {"name":"Test event rule","ruleType":"EVENT_TYPE","targetEventType":"TEST","enabled":false}
            """;
        String response = mvc.perform(post("/api/v1/rules").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk()).andExpect(jsonPath("$.enabled").value(false))
            .andReturn().getResponse().getContentAsString();
        Long ruleId = new com.fasterxml.jackson.databind.ObjectMapper().readTree(response).get("id").longValue();
        try {
            mvc.perform(patch("/api/v1/rules/{id}/toggle", ruleId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true));
            Device device = new Device();
            device.setDeviceId("management-test"); device.setName("Management test");
            device.setStatus(DeviceStatus.ONLINE); device.setLastSeenAt(Instant.now()); devices.saveAndFlush(device);
            Incident incident = new Incident();
            incident.setDeviceId(device.getDeviceId()); incident.setRuleId(ruleId); incident.setRuleName("Test event rule");
            incident.setStatus(IncidentStatus.OPEN); incident.setCreatedAt(Instant.now()); incident.setUpdatedAt(Instant.now());
            incident.setOccurrenceCount(1); incidents.saveAndFlush(incident);
            mvc.perform(patch("/api/v1/incidents/{id}/acknowledge", incident.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACKNOWLEDGED"));
            mvc.perform(patch("/api/v1/incidents/{id}/resolve", incident.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolvedAt").isNotEmpty());
            mvc.perform(patch("/api/v1/incidents/{id}/acknowledge", incident.getId()))
                .andExpect(status().isConflict());
            mvc.perform(get("/api/v1/dashboard/snapshot")).andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.totalDevices").isNumber())
                .andExpect(jsonPath("$.events").isArray()).andExpect(jsonPath("$.outbox").isArray());
        } finally { rules.deleteById(ruleId); }
    }

    @Test void streamReceivesCommittedEvents() throws Exception {
        var result = mvc.perform(get("/api/v1/stream")).andExpect(status().isOk())
            .andExpect(request().asyncStarted()).andReturn();
        try {
            String body = """
                [{"eventId":"stream-test","deviceId":"stream-device","eventType":"READING",
                  "deviceTimestamp":"%s","payload":{"temperature":95}}]
                """.formatted(Instant.now());
            mvc.perform(post("/api/v1/events/batch").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
            long deadline = System.nanoTime() + 10_000_000_000L;
            String stream = "";
            while (System.nanoTime() < deadline) {
                stream = result.getResponse().getContentAsString();
                if (stream.contains("event:NEW_EVENT")) break;
                Thread.sleep(50);
            }
            assertThat(stream).contains("event:NEW_EVENT").contains("stream-test");
        } finally { result.getRequest().getAsyncContext().complete(); }
    }

    @Test void showcaseCreatesOneIncidentAndIsSafeToRepeat() throws Exception {
        mvc.perform(post("/api/v1/demo/run-showcase"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.normal.acceptedCount").value(2))
            .andExpect(jsonPath("$.duplicate.duplicateCount").value(1))
            .andExpect(jsonPath("$.spike.acceptedCount").value(3));
        long deadline = System.nanoTime() + 10_000_000_000L;
        List<Incident> matches = List.of();
        while (System.nanoTime() < deadline) {
            matches = incidents.findAll().stream()
                .filter(i -> "sensor-blr-01".equals(i.getDeviceId())
                    && "High Temperature Alert".equals(i.getRuleName()))
                .toList();
            if (matches.size() == 1 && matches.get(0).getOccurrenceCount() == 3) break;
            Thread.sleep(50);
        }
        assertThat(matches).hasSize(1);
        assertThat(matches.get(0).getStatus()).isEqualTo(IncidentStatus.OPEN);
        assertThat(matches.get(0).getOccurrenceCount()).isEqualTo(3);
        mvc.perform(post("/api/v1/demo/run-showcase"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.normal.duplicateCount").value(2))
            .andExpect(jsonPath("$.spike.duplicateCount").value(3));
    }
}
