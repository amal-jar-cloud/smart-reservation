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
 * Business rules for reservations. Thread-safe: no mutable fields, and every call
 * uses its own database connection and transaction.
 */
public class ReservationService {

    /** PostgreSQL SQLSTATE for an exclusion constraint violation. */
    private static final String EXCLUSION_VIOLATION = "23P01";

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
                // Layer 2: the database itself refused an overlap that the code check missed.
                if (EXCLUSION_VIOLATION.equals(e.getSQLState())) {
                    throw new ReservationConflictException("Resource is already reserved in this period");
                }
                throw new SrmsException("Database error: " + e.getMessage());
            } catch (SrmsException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new SrmsException("Cannot reach the database: " + e.getMessage());
        }
    }

    private ReservationDto insertIfFree(Connection c, CreateReservationCommand cmd)
            throws SQLException, SrmsException {

        // Step 1 (layer 1): lock the resource row. Other bookings of THIS resource wait here
        // until we commit. Bookings of other resources are not affected.
        String resourceName = null;
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT name, status FROM resources WHERE id = ? FOR UPDATE")) {
            ps.setLong(1, cmd.resourceId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new ResourceNotFoundException("Resource " + cmd.resourceId() + " does not exist");
                }
                if (!"ACTIVE".equals(rs.getString("status"))) {
                    throw new ResourceUnavailableException("Resource is not active");
                }
                resourceName = rs.getString("name");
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

        // Step 3: overlap check. Because the lock is held, this sees every committed booking.
        try (PreparedStatement ps = c.prepareStatement("""
                SELECT count(*) FROM reservations
                WHERE resource_id = ?
                  AND status = 'CONFIRMED'
                  AND tstzrange(start_time, end_time) && tstzrange(?::timestamptz, ?::timestamptz)""")) {
            ps.setLong(1, cmd.resourceId());
            ps.setObject(2, toOffset(cmd.startTime()));
            ps.setObject(3, toOffset(cmd.endTime()));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                if (rs.getLong(1) > 0) {
                    throw new ReservationConflictException("Resource is already reserved in this period");
                }
            }
        }

        // Step 4: insert and return the generated id.
        long id;
        try (PreparedStatement ps = c.prepareStatement("""
                INSERT INTO reservations (resource_id, user_id, start_time, end_time, status, purpose)
                VALUES (?, ?, ?, ?, 'CONFIRMED', ?)
                RETURNING id""")) {
            ps.setLong(1, cmd.resourceId());
            ps.setLong(2, cmd.userId());
            ps.setObject(3, toOffset(cmd.startTime()));
            ps.setObject(4, toOffset(cmd.endTime()));
            ps.setString(5, cmd.purpose());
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
    }

    /** JDBC sends OffsetDateTime as timestamptz, so the database compares real instants. */
    private static OffsetDateTime toOffset(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}