package com.hams.dto.response;

import java.time.LocalDateTime;

import com.hams.entity.Notification;
import com.hams.entity.NotificationType;

public record NotificationResponse(
        Long notificationId,
        NotificationType type,
        String message,
        Long appointmentId,
        boolean read,
        LocalDateTime createdAt
) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getMessage(),
                notification.getAppointment() == null ? null : notification.getAppointment().getId(),
                notification.isRead(),
                notification.getCreatedAt());
    }
}