package com.smartreservation.common.dto;

import com.smartreservation.common.enums.ReservationStatus;
import java.io.Serializable;
import java.time.Instant;

/** Instants are UTC. The browser converts them to the user's time zone for display. */
public record ReservationDto(
        long id,
        long resourceId,
        String resourceName,
        long userId,
        String userName,
        Instant startTime,
        Instant endTime,
        ReservationStatus status,
        String purpose) implements Serializable {
}