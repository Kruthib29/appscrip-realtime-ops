package com.ops.service;
import com.ops.dto.DashboardSnapshot;
import com.ops.model.*;
import com.ops.repository.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class DashboardService {
    private final DeviceRepository devices;
    private final DeviceEventRepository events;
    private final IncidentRepository incidents;
    private final RuleRepository rules;
    private final RuleEvaluationLogRepository evaluations;
    private final NotificationOutboxRepository outbox;
    private final IngestionErrorLogRepository errors;
    public DashboardService(DeviceRepository devices, DeviceEventRepository events, IncidentRepository incidents,
            RuleRepository rules, RuleEvaluationLogRepository evaluations, NotificationOutboxRepository outbox,
            IngestionErrorLogRepository errors) {
        this.devices = devices; this.events = events; this.incidents = incidents; this.rules = rules;
        this.evaluations = evaluations; this.outbox = outbox; this.errors = errors;
    }
    @Transactional(readOnly = true)
    public DashboardSnapshot snapshot() {
        var latestEvents = events.findAll(PageRequest.of(0, 50,
            Sort.by(Sort.Order.desc("ingestedAt"), Sort.Order.desc("id")))).getContent();
        var latestLogs = evaluations.findAll(PageRequest.of(0, 30,
            Sort.by(Sort.Order.desc("evaluatedAt"), Sort.Order.desc("id")))).getContent();
        var summary = new DashboardSnapshot.Summary(devices.count(), devices.countByStatus(DeviceStatus.ONLINE),
            devices.countByStatus(DeviceStatus.OFFLINE), incidents.countByStatus(IncidentStatus.OPEN), events.count());
        return new DashboardSnapshot(devices.findAll(), latestEvents, incidents.findAll(), rules.findAll(),
            latestLogs, outbox.findAll(), errors.findAll(), summary);
    }
}
