package com.ops.dto;
import com.ops.model.*;
import java.util.List;
public record DashboardSnapshot(List<Device> devices, List<DeviceEvent> events, List<Incident> incidents,
    List<Rule> rules, List<RuleEvaluationLog> evaluations, List<NotificationOutbox> outbox,
    List<IngestionErrorLog> ingestionErrors, Summary summary) {
    public record Summary(long totalDevices, long onlineDevices, long offlineDevices,
        long openIncidents, long totalEvents) {}
}
