package com.smartreservation.common.dto;

import com.smartreservation.common.enums.ReservationStatus;
import java.io.Serializable;
import java.time.Instant;

/** One line of the activity feed: a reservation that was booked (CONFIRMED) or cancelled, and when. */
public record ActivityDto(
        long reservationId,
        String resourceName,
        String userName,
        ReservationStatus status,
        Instant at) implements Serializable {
}