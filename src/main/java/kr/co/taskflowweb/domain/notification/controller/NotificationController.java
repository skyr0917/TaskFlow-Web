package kr.co.taskflowweb.domain.notification.controller;

import kr.co.taskflowweb.domain.notification.dto.NotificationResponse;
import kr.co.taskflowweb.domain.notification.service.NotificationService;
import kr.co.taskflowweb.domain.notification.service.SseEmitterService;
import kr.co.taskflowweb.global.common.ApiResponse;
import kr.co.taskflowweb.global.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final SseEmitterService sseEmitterService;

    @GetMapping
    public ApiResponse<List<NotificationResponse>> getAll(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ApiResponse.ok(notificationService.getAll(userDetails.getId()));
    }

    @GetMapping("/unread")
    public ApiResponse<List<NotificationResponse>> getUnread(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ApiResponse.ok(notificationService.getUnread(userDetails.getId()));
    }

    @GetMapping("/unread-count")
    public ApiResponse<Long> getUnreadCount(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ApiResponse.ok(notificationService.getUnreadCount(userDetails.getId()));
    }

    @PatchMapping("/{id}/read")
    public ApiResponse<Void> markAsRead(@PathVariable Long id) {
        notificationService.markAsRead(id);
        return ApiResponse.ok();
    }

    @PatchMapping("/read-all")
    public ApiResponse<Void> markAllAsRead(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        notificationService.markAllAsRead(userDetails.getId());
        return ApiResponse.ok();
    }

    @GetMapping("/stream")
    public SseEmitter subscribe(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return sseEmitterService.subscribe(userDetails.getId());
    }
}
