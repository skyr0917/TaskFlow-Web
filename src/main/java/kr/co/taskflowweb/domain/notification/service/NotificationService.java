package kr.co.taskflowweb.domain.notification.service;

import kr.co.taskflowweb.domain.notification.dto.NotificationResponse;
import kr.co.taskflowweb.domain.notification.entity.Notification;
import kr.co.taskflowweb.domain.notification.entity.NotificationType;
import kr.co.taskflowweb.domain.notification.repository.NotificationRepository;
import kr.co.taskflowweb.domain.schedule.entity.Schedule;
import kr.co.taskflowweb.domain.schedule.repository.ScheduleRepository;
import kr.co.taskflowweb.domain.user.entity.User;
import kr.co.taskflowweb.global.error.BusinessException;
import kr.co.taskflowweb.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final ScheduleRepository scheduleRepository;
    private final SseEmitterService sseEmitterService;

    @Transactional
    public NotificationResponse create(User user, String title, String content, NotificationType type) {
        Notification notification = Notification.builder()
                .user(user)
                .title(title)
                .content(content)
                .type(type)
                .build();
        notificationRepository.save(notification);

        NotificationResponse response = NotificationResponse.from(notification);
        sseEmitterService.send(user.getId(), response);
        return response;
    }

    public List<NotificationResponse> getUnread(Long userId) {
        return notificationRepository.findAllByUserIdAndIsReadFalse(userId).stream()
                .map(NotificationResponse::from)
                .toList();
    }

    public List<NotificationResponse> getAll(Long userId) {
        return notificationRepository.findAllByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(NotificationResponse::from)
                .toList();
    }

    @Transactional
    public void markAsRead(Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOTIFICATION_NOT_FOUND));
        notification.markAsRead();
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> unread = notificationRepository.findAllByUserIdAndIsReadFalse(userId);
        unread.forEach(Notification::markAsRead);
    }

    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndIsReadFalse(userId);
    }

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void processScheduleReminders() {
        LocalDateTime now = LocalDateTime.now();
        List<Schedule> schedules = scheduleRepository.findAllByNotifiedFalseAndStartTimeBefore(
                now.plusMinutes(60));

        for (Schedule schedule : schedules) {
            if (schedule.getNotifyBefore() == null) continue;

            LocalDateTime notifyTime = schedule.getStartTime().minusMinutes(schedule.getNotifyBefore());
            if (!now.isBefore(notifyTime)) {
                create(schedule.getUser(),
                        "일정 알림: " + schedule.getTitle(),
                        schedule.getStartTime() + "에 시작하는 일정이 있습니다.",
                        NotificationType.SCHEDULE_REMINDER);
                schedule.markNotified();
            }
        }
    }
}
