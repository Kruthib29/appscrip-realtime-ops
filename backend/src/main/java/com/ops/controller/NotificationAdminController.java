package com.ops.controller;
import com.ops.service.NotificationService;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/api/v1/admin/notifications")
@CrossOrigin(origins = "*")
public class NotificationAdminController {
    private final NotificationService notifications;
    public NotificationAdminController(NotificationService notifications) { this.notifications = notifications; }
    @GetMapping("/simulate-failure")
    public Map<String, Boolean> simulationStatus() {
        return Map.of("fail", notifications.isSimulatingFailure());
    }
    @PostMapping("/simulate-failure")
    public Map<String, Boolean> simulate(@RequestParam(defaultValue = "false") boolean fail) {
        return Map.of("fail", notifications.setSimulateFailure(fail));
    }
}
