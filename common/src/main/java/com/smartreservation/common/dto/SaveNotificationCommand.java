package com.smartreservation.common.dto;

import com.smartreservation.common.enums.EventType;
import java.io.Serializable;

/** eventId makes saving idempotent: JMS may deliver the same event twice. */
public record SaveNotificationCommand(
        String eventId,
        long userId,
        Long reservationId,
        EventType type,
        String message) implements Serializable {
}