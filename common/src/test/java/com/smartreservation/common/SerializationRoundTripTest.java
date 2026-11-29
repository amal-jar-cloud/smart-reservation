package com.smartreservation.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import com.smartreservation.common.dto.ReservationDto;
import com.smartreservation.common.enums.EventType;
import com.smartreservation.common.enums.ReservationStatus;
import com.smartreservation.common.event.ReservationEvent;
import com.smartreservation.common.exception.ReservationConflictException;
import com.smartreservation.common.exception.SrmsException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** RMI sends objects with Java serialization, so every contract type must survive a round trip. */
class SerializationRoundTripTest {

    private static final ReservationDto RESERVATION = new ReservationDto(
            1L, 2L, "Room A", 3L, "Test User",
            Instant.parse("2026-12-01T09:00:00Z"),
            Instant.parse("2026-12-01T10:00:00Z"),
            ReservationStatus.CONFIRMED,
            "Study session");

    @Test
    void reservationDtoSurvivesSerialization() throws Exception {
        assertEquals(RESERVATION, roundTrip(RESERVATION));
    }

    @Test
    void eventSurvivesSerialization() throws Exception {
        ReservationEvent event = ReservationEvent.of(EventType.RESERVATION_CREATED, RESERVATION);
        assertEquals(event, roundTrip(event));
    }

    @Test
    void businessExceptionKeepsTypeAndMessage() throws Exception {
        SrmsException copy = roundTrip(new ReservationConflictException("Slot already taken"));
        assertInstanceOf(ReservationConflictException.class, copy);
        assertEquals("Slot already taken", copy.getMessage());
    }

    @SuppressWarnings("unchecked")
    private static <T> T roundTrip(T value) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(value);
        }
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            return (T) in.readObject();
        }
    }
}