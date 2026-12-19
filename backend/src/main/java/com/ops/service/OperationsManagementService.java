package com.ops.service;
import com.ops.dto.RuleRequest;
import com.ops.model.*;
import com.ops.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.Set;
@Service
public class OperationsManagementService {
    private final RuleRepository rules;
    private final IncidentRepository incidents;
    private final DeviceRepository devices;
    private final LiveUpdates updates;
    public OperationsManagementService(RuleRepository rules, IncidentRepository incidents,
            DeviceRepository devices, LiveUpdates updates) {
        this.rules = rules; this.incidents = incidents; this.devices = devices; this.updates = updates;
    }
    @Transactional
    public Rule create(RuleRequest request) {
        if (request.ruleType() == RuleType.THRESHOLD &&
                (request.metricKey() == null || request.metricKey().isBlank()
                || request.thresholdValue() == null || !Double.isFinite(request.thresholdValue())
                || !Set.of(">", ">=", "<", "<=", "=", "==", "!=").contains(
                    request.operator() == null ? "" : request.operator())))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Threshold rules require a metric, operator and finite threshold");
        if (request.ruleType() == RuleType.EVENT_TYPE &&
                (request.targetEventType() == null || request.targetEventType().isBlank()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Event type rules require targetEventType");
        if (request.ruleType() == RuleType.OFFLINE && request.offlineTimeoutSeconds() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Offline rules require a timeout");
        Rule rule = new Rule();
        rule.setName(request.name()); rule.setRuleType(request.ruleType());
        rule.setMetricKey(request.metricKey()); rule.setOperator(request.operator());
        rule.setThresholdValue(request.thresholdValue()); rule.setTargetEventType(request.targetEventType());
        rule.setOfflineTimeoutSeconds(request.offlineTimeoutSeconds());
        rule.setEnabled(request.enabled() == null || request.enabled());
        return rules.save(rule);
    }
    @Transactional
    public Rule toggle(Long id) {
        Rule rule = rules.findLocked(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rule not found"));
        rule.setEnabled(!rule.isEnabled());
        return rule;
    }
    @Transactional
    public Incident transition(Long id, IncidentStatus target) {
        String deviceId = incidents.findDeviceId(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Incident not found"));
        devices.findLocked(deviceId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Device not found"));
        Incident incident = incidents.findById(id).orElseThrow();
        if (incident.getStatus() == target) return incident;
        if (incident.getStatus() == IncidentStatus.RESOLVED)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Resolved incidents cannot be acknowledged");
        Instant now = Instant.now();
        incident.setStatus(target); incident.setUpdatedAt(now);
        if (target == IncidentStatus.RESOLVED) incident.setResolvedAt(now);
        updates.publish("INCIDENT_UPDATED", incident);
        return incident;
    }
}
