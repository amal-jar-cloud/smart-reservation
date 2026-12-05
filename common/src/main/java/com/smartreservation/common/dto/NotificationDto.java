package com.smartreservation.common.dto;

import com.smartreservation.common.enums.EventType;
import java.io.Serializable;
import java.time.Instant;

public record NotificationDto(
        long id,
        long userId,
        Long reservationId,
        EventType type,
        String message,
        boolean read,
        Instant createdAt) implements Serializable {
}