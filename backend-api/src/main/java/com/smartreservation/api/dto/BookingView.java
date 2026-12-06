package com.smartreservation.api.dto;

import com.smartreservation.api.security.AuthenticatedUser;
import com.smartreservation.common.dto.ReservationDto;
import java.time.Instant;

/**
 * A booking as seen by one viewer. Everyone sees WHEN a resource is taken. The booker's name and the
 * purpose are visible only to the booking's owner and to administrators.
 */
public record BookingView(
        long id,
        long resourceId,
        String resourceName,
        Instant startTime,
        Instant endTime,
        String status,
        String bookedBy,
        String purpose,
        boolean mine) {

    public static BookingView of(ReservationDto d, AuthenticatedUser viewer) {
        boolean mine = d.userId() == viewer.userId();
        boolean detail = mine || viewer.isAdmin();
        return new BookingView(
                d.id(),
                d.resourceId(),
                d.resourceName(),
                d.startTime(),
                d.endTime(),
                d.status().name(),
                detail ? d.userName() : null,
                detail ? d.purpose() : null,
                mine);
    }
}