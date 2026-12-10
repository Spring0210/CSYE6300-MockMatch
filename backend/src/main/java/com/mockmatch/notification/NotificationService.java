package com.mockmatch.notification;

import com.mockmatch.common.ApiException;
import com.mockmatch.notification.NotificationDtos.AuditLogView;
import com.mockmatch.notification.NotificationDtos.NotificationView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/** Reading side of the notification inbox and the audit log. */
@Service
public class NotificationService {
    private final NotificationRepository notifications;
    private final AuditLogRepository auditLog;
    private final Clock clock;

    public NotificationService(NotificationRepository notifications, AuditLogRepository auditLog, Clock clock) {
        this.notifications = notifications;
        this.auditLog = auditLog;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<NotificationView> latest(Long userId) {
        return notifications.findTop50ByRecipientIdOrderByCreatedAtDescIdDesc(userId).stream()
                .map(NotificationView::of).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return notifications.countByRecipientIdAndReadAtIsNull(userId);
    }

    @Transactional
    public void markRead(Long userId, Long id) {
        notifications.findByIdAndRecipientId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Notification not found"))
                .markRead(Instant.now(clock));
    }

    @Transactional
    public void markAllRead(Long userId) {
        notifications.markAllRead(userId, Instant.now(clock));
    }

    @Transactional(readOnly = true)
    public List<AuditLogView> auditLog() {
        return auditLog.findTop200ByOrderByOccurredAtDescIdDesc().stream().map(AuditLogView::of).toList();
    }
}
