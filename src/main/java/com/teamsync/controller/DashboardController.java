package com.teamsync.controller;

import com.teamsync.dto.WorkspaceDto.*;
import com.teamsync.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardResponse> getDashboard(
            @RequestParam(required = false) Long projectId) {
        return ResponseEntity.ok(dashboardService.getDashboard(projectId));
    }

    @GetMapping("/notifications")
    public ResponseEntity<List<NotificationResponse>> getNotifications() {
        return ResponseEntity.ok(dashboardService.getMyNotifications());
    }

    @PatchMapping("/notifications/{id}/read")
    public ResponseEntity<NotificationResponse> markRead(@PathVariable Long id) {
        return ResponseEntity.ok(dashboardService.markNotificationRead(id));
    }

    @PatchMapping("/notifications/read-all")
    public ResponseEntity<Map<String, String>> markAllRead() {
        dashboardService.markAllNotificationsRead();
        return ResponseEntity.ok(Map.of("message", "All notifications marked as read"));
    }
}
