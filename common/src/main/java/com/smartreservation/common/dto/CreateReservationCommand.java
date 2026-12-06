package com.smartreservation.common.dto;

import java.io.Serializable;
import java.time.Instant;

/** seats = how many places of the resource this booking takes (1 for a desk, more for a shared room). */
public record CreateReservationCommand(
        long userId,
        long resourceId,
        Instant startTime,
        Instant endTime,
        String purpose,
        int seats) implements Serializable {
}