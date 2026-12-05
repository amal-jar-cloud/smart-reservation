package com.smartreservation.api.dto;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** The user is NOT in this body: it comes from the JWT. */
public record CreateReservationRequest(
        @NotNull Long resourceId,
        @NotNull Instant startTime,
        @NotNull Instant endTime,
        String purpose) {
}