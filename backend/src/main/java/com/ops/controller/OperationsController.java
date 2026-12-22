package com.ops.controller;
import com.ops.model.*;
import com.ops.repository.*;
import org.springframework.data.domain.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.ops.dto.*;
import com.ops.service.*;
import jakarta.validation.Valid;
@RestController
@RequestMapping("/api/v1")
@CrossOrigin(origins = "*")
public class OperationsController {
    private final DeviceRepository devices;
    private final IncidentRepository incidents;
    private final RuleRepository rules;
    private final RuleEvaluationLogRepository logs;
    private final DashboardService dashboard;
    private final DemoShowcaseService demo;
    private final OperationsManagementService management;
    public OperationsController(DeviceRepository devices, IncidentRepository incidents,
            RuleRepository rules, RuleEvaluationLogRepository logs, DashboardService dashboard,
            OperationsManagementService management, DemoShowcaseService demo) {
        this.devices = devices; this.incidents = incidents; this.rules = rules; this.logs = logs;
        this.dashboard = dashboard; this.management = management; this.demo = demo;
    }
    @PostMapping("/demo/run-showcase") public DemoShowcaseService.ShowcaseResult runShowcase() {
        return demo.run();
    }
    @GetMapping("/devices") public Page<Device> devices(Pageable page) { return devices.findAll(page); }
    @GetMapping("/incidents") public Page<Incident> incidents(Pageable page) { return incidents.findAll(page); }
    @GetMapping("/rules") public Page<Rule> rules(Pageable page) { return rules.findAll(page); }
    @GetMapping("/evaluations") public Page<RuleEvaluationLog> evaluations(Pageable page) { return logs.findAll(page); }
    @GetMapping("/dashboard/snapshot") public DashboardSnapshot snapshot() { return dashboard.snapshot(); }
    @PostMapping("/rules") public Rule createRule(@Valid @RequestBody RuleRequest request) {
        return management.create(request);
    }
    @PatchMapping("/rules/{id}/toggle") public Rule toggleRule(@PathVariable Long id) {
        return management.toggle(id);
    }
    @PatchMapping("/incidents/{id}/acknowledge") public Incident acknowledge(@PathVariable Long id) {
        return management.transition(id, IncidentStatus.ACKNOWLEDGED);
    }
    @PatchMapping("/incidents/{id}/resolve") public Incident resolve(@PathVariable Long id) {
        return management.transition(id, IncidentStatus.RESOLVED);
    }
}
