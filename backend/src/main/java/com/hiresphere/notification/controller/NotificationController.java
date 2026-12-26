package com.hiresphere.notification.controller;

import com.hiresphere.common.dto.ApiResponse;
import com.hiresphere.notification.dto.NotificationResponse;
import com.hiresphere.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * In-app notification endpoints (FR-NOT-01, FR-NOT-02).
 *
 * <ul>
 *   <li>GET   /api/notifications         — list all notifications</li>
 *   <li>GET   /api/notifications/unread  — unread count</li>
 *   <li>PATCH /api/notifications/{id}/read     — mark one as read</li>
 *   <li>PATCH /api/notifications/read-all      — mark all as read</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Notifications", description = "In-app notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get all notifications for the current user", description = "FR-NOT-02")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getNotifications(
            Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok(
                notificationService.getUserNotifications(auth.getName())));
    }

    @GetMapping("/unread")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get unread notification count")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getUnreadCount(Authentication auth) {
        long count = notificationService.getUnreadCount(auth.getName());
        return ResponseEntity.ok(ApiResponse.ok(Map.of("unreadCount", count)));
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Mark a notification as read", description = "FR-NOT-02")
    public ResponseEntity<ApiResponse<Void>> markRead(
            @PathVariable Long id, Authentication auth) {
        notificationService.markRead(auth.getName(), id);
        return ResponseEntity.ok(ApiResponse.ok("Notification marked as read", null));
    }

    @PatchMapping("/read-all")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Mark all notifications as read")
    public ResponseEntity<ApiResponse<Void>> markAllRead(Authentication auth) {
        notificationService.markAllRead(auth.getName());
        return ResponseEntity.ok(ApiResponse.ok("All notifications marked as read", null));
    }
}
