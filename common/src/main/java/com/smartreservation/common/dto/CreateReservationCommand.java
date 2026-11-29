package com.smartreservation.common.dto;

import java.io.Serializable;
import java.time.Instant;

public record CreateReservationCommand(
        long userId,
        long resourceId,
        Instant startTime,
        Instant endTime,
        String purpose) implements Serializable {
}