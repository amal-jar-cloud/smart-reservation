package com.smartreservation.common.dto;

import java.io.Serializable;
import java.time.Instant;

public record UpdateReservationCommand(
        long reservationId,
        long requesterId,
        boolean requesterIsAdmin,
        Instant startTime,
        Instant endTime,
        String purpose) implements Serializable {
}