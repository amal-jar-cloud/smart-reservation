package com.smartreservation.api.dto;

import java.time.Instant;

/** Temporary in 6A: userId comes from the body. In 6B it is taken from the JWT instead. */
public record CreateReservationRequest(
        long userId,
        long resourceId,
        Instant startTime,
        Instant endTime,
        String purpose) {
}