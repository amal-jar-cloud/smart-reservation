package com.smartreservation.server.service;

import com.smartreservation.common.dto.CreateReservationCommand;
import com.smartreservation.common.dto.ReservationDto;
import com.smartreservation.common.enums.ReservationStatus;
import com.smartreservation.common.exception.InvalidReservationException;
import com.smartreservation.common.exception.ReservationConflictException;
import com.smartreservation.common.exception.ResourceNotFoundException;
import com.smartreservation.common.exception.ResourceUnavailableException;
import com.smartreservation.common.exception.SrmsException;
import com.smartreservation.common.exception.UserNotFoundException;
import com.smartreservation.server.db.Database;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

/**
 * Business rules for reservations. Thread-safe: no mutable fields, and every call uses its own
 * connection and transaction. Capacity is enforced here, under a row lock on the resource.
 */
public class ReservationService {

    public ReservationDto createReservation(CreateReservationCommand cmd) throws SrmsException {
        validate(cmd);
        try (Connection c = Database.connect()) {
            c.setAutoCommit(false);
            try {
                ReservationDto created = insertIfFree(c, cmd);
                c.commit();
                return created;
            } catch (SQLException e) {
                c.rollback();
                throw new SrmsException("Database error: " + e.getMessage());
            } catch (SrmsException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new SrmsException("Cannot reach the database: " + e.getMessage());
        }
    }

    /** Seats still free for [start, end). Zero if the resource is not ACTIVE. */
    public int freeSeats(long resourceId, Instant start, Instant end) throws SrmsException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement("SELECT status, capacity FROM resources WHERE id = ?")) {
            ps.setLong(1, resourceId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new ResourceNotFoundException("Resource " + resourceId + " does not exist");
                }
                if (!"ACTIVE".equals(rs.getString("status"))) {
                    return 0;
                }
                int capacity = rs.getInt("capacity");
                return Math.max(0, capacity - seatsTaken(c, resourceId, start, end));
            }
        } catch (SQLException e) {
            throw new SrmsException("Database error: " + e.getMessage());
        }
    }

    private ReservationDto insertIfFree(Connection c, CreateReservationCommand cmd)
            throws SQLException, SrmsException {

        // Step 1: lock the resource row. Bookings of THIS resource queue here until we commit.
        String resourceName = null;
        int capacity = 0;
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT name, status, capacity FROM resources WHERE id = ? FOR UPDATE")) {
            ps.setLong(1, cmd.resourceId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new ResourceNotFoundException("Resource " + cmd.resourceId() + " does not exist");
                }
                if (!"ACTIVE".equals(rs.getString("status"))) {
                    throw new ResourceUnavailableException("Resource is not active");
                }
                resourceName = rs.getString("name");
                capacity = rs.getInt("capacity");
            }
        }

        // Step 2: the user must exist, and we need the name for the returned DTO.
        String userName = null;
        try (PreparedStatement ps = c.prepareStatement("SELECT full_name FROM users WHERE id = ?")) {
            ps.setLong(1, cmd.userId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new UserNotFoundException("User " + cmd.userId() + " does not exist");
                }
                userName = rs.getString(1);
            }
        }

        // Step 3: capacity check. The lock is held, so this sees every committed booking.
        int free = capacity - seatsTaken(c, cmd.resourceId(), cmd.startTime(), cmd.endTime());
        if (cmd.seats() > free) {
            throw new ReservationConflictException(free <= 0
                    ? "This resource is full for this period"
                    : "Only " + free + " seat(s) left for this period, you asked for " + cmd.seats());
        }

        // Step 4: insert and return the generated id.
        long id;
        try (PreparedStatement ps = c.prepareStatement("""
                INSERT INTO reservations (resource_id, user_id, start_time, end_time, status, purpose, seats)
                VALUES (?, ?, ?, ?, 'CONFIRMED', ?, ?)
                RETURNING id""")) {
            ps.setLong(1, cmd.resourceId());
            ps.setLong(2, cmd.userId());
            ps.setObject(3, toOffset(cmd.startTime()));
            ps.setObject(4, toOffset(cmd.endTime()));
            ps.setString(5, cmd.purpose());
            ps.setInt(6, cmd.seats());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                id = rs.getLong(1);
            }
        }

        return new ReservationDto(
                id,
                cmd.resourceId(),
                resourceName,
                cmd.userId(),
                userName,
                cmd.startTime(),
                cmd.endTime(),
                ReservationStatus.CONFIRMED,
                cmd.purpose());
    }

    /** Sum of seats of confirmed bookings that overlap [start, end). */
    private static int seatsTaken(Connection c, long resourceId, Instant start, Instant end) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                SELECT COALESCE(SUM(seats), 0) FROM reservations
                WHERE resource_id = ? AND status = 'CONFIRMED'
                  AND tstzrange(start_time, end_time) && tstzrange(?::timestamptz, ?::timestamptz)""")) {
            ps.setLong(1, resourceId);
            ps.setObject(2, toOffset(start));
            ps.setObject(3, toOffset(end));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static void validate(CreateReservationCommand cmd) throws InvalidReservationException {
        if (cmd.startTime() == null || cmd.endTime() == null) {
            throw new InvalidReservationException("Start and end time are required");
        }
        if (!cmd.endTime().isAfter(cmd.startTime())) {
            throw new InvalidReservationException("End must be after start");
        }
        if (cmd.startTime().isBefore(Instant.now().truncatedTo(ChronoUnit.SECONDS))) {
            throw new InvalidReservationException("Cannot reserve a time in the past");
        }
        if (cmd.seats() < 1) {
            throw new InvalidReservationException("Seats must be at least 1");
        }
    }

    private static OffsetDateTime toOffset(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}