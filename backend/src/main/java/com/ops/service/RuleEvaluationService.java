package com.ops.service;
import com.ops.model.*;
import com.ops.repository.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;
@Service
public class RuleEvaluationService {
    private final DeviceRepository devices;
    private final DeviceEventRepository events;
    private final RuleRepository rules;
    private final IncidentRepository incidents;
    private final RuleEvaluationLogRepository logs;
    private final NotificationOutboxRepository outbox;
    private final ObjectMapper json;
    private final LiveUpdates updates;
    public RuleEvaluationService(DeviceRepository devices, DeviceEventRepository events,
            RuleRepository rules, IncidentRepository incidents, RuleEvaluationLogRepository logs,
            NotificationOutboxRepository outbox, ObjectMapper json, LiveUpdates updates) {
        this.devices = devices; this.events = events; this.rules = rules; this.incidents = incidents;
        this.logs = logs; this.outbox = outbox; this.json = json;
        this.updates = updates;
    }
    @Transactional
    public void evaluate(Long id) {
        DeviceEvent event = events.findLocked(id).orElseThrow();
        if (event.getProcessingStatus() != ProcessingStatus.PENDING) return;
        Device device = devices.findLocked(event.getDeviceId()).orElseThrow();
        Instant now = Instant.now();
        for (Rule rule : rules.findByEnabledTrue()) {
            Outcome outcome = match(rule, event, device, now);
            record(rule, device.getDeviceId(), event.getEventId(), outcome, now);
        }
        event.setProcessingStatus(ProcessingStatus.PROCESSED);
    }
    @Transactional
    public void checkOffline(String deviceId) {
        Device device = devices.findLocked(deviceId).orElse(null);
        if (device == null) return;
        Instant now = Instant.now();
        boolean offline = false;
        for (Rule rule : rules.findByEnabledTrue()) {
            if (rule.getRuleType() != RuleType.OFFLINE) continue;
            Outcome outcome = offlineMatch(rule, device, now);
            offline |= outcome.matched();
            record(rule, deviceId, null, outcome, now);
        }
        DeviceStatus status = offline ? DeviceStatus.OFFLINE : DeviceStatus.ONLINE;
        if (device.getStatus() != status) {
            device.setStatus(status);
            updates.publish("DEVICE_STATUS", device);
        }
    }
    @Transactional
    public void markFailed(Long id) {
        events.findById(id).ifPresent(e -> {
            if (e.getProcessingStatus() == ProcessingStatus.PENDING) e.setProcessingStatus(ProcessingStatus.FAILED);
        });
    }
    private record Outcome(boolean matched, String reason) {}
    private Outcome match(Rule rule, DeviceEvent event, Device device, Instant now) {
        if (rule.getRuleType() == RuleType.OFFLINE) return offlineMatch(rule, device, now);
        if (rule.getRuleType() == RuleType.EVENT_TYPE) {
            boolean match = Objects.equals(rule.getTargetEventType(), event.getEventType());
            return new Outcome(match, match ? "Event type matched" : "Event type did not match");
        }
        try {
            JsonNode payload = event.getPayloadJson() == null ? null : json.readTree(event.getPayloadJson());
            JsonNode metric = payload == null || rule.getMetricKey() == null ? null : payload.get(rule.getMetricKey());
            if (metric == null || !metric.isNumber() || rule.getThresholdValue() == null)
                return new Outcome(false, "Numeric metric or threshold missing");
            double value = metric.doubleValue(), threshold = rule.getThresholdValue();
            boolean matched = switch (Objects.toString(rule.getOperator(), "")) {
                case ">" -> value > threshold;
                case ">=" -> value >= threshold;
                case "<" -> value < threshold;
                case "<=" -> value <= threshold;
                case "=", "==" -> Double.compare(value, threshold) == 0;
                case "!=" -> Double.compare(value, threshold) != 0;
                default -> false;
            };
            return new Outcome(matched, "Metric " + rule.getMetricKey() + "=" + value
                + " compared with " + rule.getOperator() + " " + threshold);
        } catch (Exception e) {
            return new Outcome(false, "Payload could not be evaluated");
        }
    }
    private Outcome offlineMatch(Rule rule, Device device, Instant now) {
        if (device.getLastSeenAt() == null || rule.getOfflineTimeoutSeconds() == null
                || rule.getOfflineTimeoutSeconds() <= 0)
            return new Outcome(false, "Last seen time or valid timeout missing");
        boolean matched = Duration.between(device.getLastSeenAt(), now).getSeconds() >= rule.getOfflineTimeoutSeconds();
        return new Outcome(matched, matched ? "Device exceeded offline timeout" : "Device within offline timeout");
    }
    private void record(Rule rule, String deviceId, String eventId, Outcome outcome, Instant now) {
        RuleEvaluationLog log = new RuleEvaluationLog();
        log.setEventId(eventId); log.setDeviceId(deviceId); log.setRuleId(rule.getId());
        log.setRuleName(rule.getName()); log.setMatched(outcome.matched());
        log.setReason(outcome.reason()); log.setEvaluatedAt(now); logs.save(log);
        if (!outcome.matched()) return;
        Optional<Incident> existing = incidents.findFirstByDeviceIdAndRuleIdAndStatusIn(
            deviceId, rule.getId(), List.of(IncidentStatus.OPEN, IncidentStatus.ACKNOWLEDGED));
        if (existing.isPresent()) {
            Incident incident = existing.get();
            incident.setOccurrenceCount(incident.getOccurrenceCount() + 1);
            incident.setUpdatedAt(now);
            updates.publish("INCIDENT_UPDATED", incident);
            return;
        }
        Incident incident = new Incident();
        incident.setDeviceId(deviceId); incident.setRuleId(rule.getId()); incident.setRuleName(rule.getName());
        incident.setStatus(IncidentStatus.OPEN); incident.setSeverity("WARNING");
        incident.setSummary(rule.getName() + " for " + deviceId + ": " + outcome.reason());
        incident.setOccurrenceCount(1); incident.setCreatedAt(now); incident.setUpdatedAt(now);
        incidents.save(incident);
        updates.publish("INCIDENT_UPDATED", incident);
        NotificationOutbox notification = new NotificationOutbox();
        notification.setIncidentId(incident.getId()); notification.setChannel("DEFAULT");
        ObjectNode payload = json.createObjectNode();
        payload.put("incidentId", incident.getId()); payload.put("deviceId", deviceId);
        payload.put("summary", incident.getSummary());
        notification.setPayload(payload.toString()); notification.setStatus(OutboxStatus.PENDING);
        notification.setRetryCount(0); notification.setNextRetryAt(now); outbox.save(notification);
        updates.publish("OUTBOX_UPDATED", notification);
    }
}
