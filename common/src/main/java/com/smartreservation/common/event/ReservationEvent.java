package com.smartreservation.common.event;

import com.smartreservation.common.dto.ReservationDto;
import com.smartreservation.common.enums.EventType;
import com.smartreservation.common.enums.ReservationStatus;
import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** A fact that already happened. Published to the JMS topic after the database commit. */
public record ReservationEvent(
        String eventId,
        EventType eventType,
        Instant occurredAt,
        long reservationId,
        long resourceId,
        String resourceName,
        long userId,
        Instant startTime,
        Instant endTime,
        ReservationStatus status) implements Serializable {

    public static ReservationEvent of(EventType type, ReservationDto reservation) {
        return new ReservationEvent(
                UUID.randomUUID().toString(),
                type,
                Instant.now(),
                reservation.id(),
                reservation.resourceId(),
                reservation.resourceName(),
                reservation.userId(),
                reservation.startTime(),
                reservation.endTime(),
                reservation.status());
    }
}