package com.smartreservation.server.service;

import com.smartreservation.common.dto.ActivityDto;
import com.smartreservation.common.dto.ReservationDto;
import com.smartreservation.common.enums.ReservationStatus;
import com.smartreservation.common.exception.ForbiddenOperationException;
import com.smartreservation.common.exception.ReservationNotFoundException;
import com.smartreservation.common.exception.ResourceNotFoundException;
import com.smartreservation.common.exception.SrmsException;
import com.smartreservation.server.db.Database;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

/** Reads, cancellations and availability checks. Each call uses its own connection and transaction. */
public class ReservationQueryService {

    private static final String SELECT_RESERVATION = """
            SELECT r.id, r.resource_id, res.name AS resource_name, r.user_id, u.full_name AS user_name,
                   r.start_time, r.end_time, r.status, r.purpose
            FROM reservations r
            JOIN resources res ON res.id = r.resource_id
            JOIN users u ON u.id = r.user_id
            """;

    public ReservationDto getReservation(long id) throws SrmsException {
        try (Connection c = Database.connect()) {
            ReservationDto dto = loadById(c, id);
            if (dto == null) {
                throw new ReservationNotFoundException("Reservation " + id + " does not exist");
            }
            return dto;
        } catch (SQLException e) {
            throw new SrmsException("Database error: " + e.getMessage());
        }
    }

    public List<ReservationDto> listUserReservations(long userId, ReservationStatus status) throws SrmsException {
        String statusName = status == null ? null : status.name();
        try (Connection c = Database.connect()) {
            return query(c, SELECT_RESERVATION
                    + " WHERE r.user_id = ? AND (?::text IS NULL OR r.status = ?) ORDER BY r.start_time DESC",
                    userId, statusName, statusName);
        } catch (SQLException e) {
            throw new SrmsException("Database error: " + e.getMessage());
        }
    }

    public List<ReservationDto> listByResource(long resourceId, Instant from, Instant to) throws SrmsException {
        try (Connection c = Database.connect()) {
            return query(c, SELECT_RESERVATION
                    + " WHERE r.resource_id = ? AND r.status = 'CONFIRMED'"
                    + " AND tstzrange(r.start_time, r.end_time) && tstzrange(?::timestamptz, ?::timestamptz)"
                    + " ORDER BY r.start_time",
                    resourceId, toOffset(from), toOffset(to));
        } catch (SQLException e) {
            throw new SrmsException("Database error: " + e.getMessage());
        }
    }

    public List<ReservationDto> listBetween(Instant from, Instant to) throws SrmsException {
        try (Connection c = Database.connect()) {
            return query(c, SELECT_RESERVATION
                    + " WHERE r.status = 'CONFIRMED'"
                    + " AND tstzrange(r.start_time, r.end_time) && tstzrange(?::timestamptz, ?::timestamptz)"
                    + " ORDER BY r.start_time",
                    toOffset(from), toOffset(to));
        } catch (SQLException e) {
            throw new SrmsException("Database error: " + e.getMessage());
        }
    }

    /** Every reservation of every user. The limit is capped, so one call cannot dump the whole table. */
    public List<ReservationDto> listAll(ReservationStatus status, int limit) throws SrmsException {
        String statusName = status == null ? null : status.name();
        try (Connection c = Database.connect()) {
            return query(c, SELECT_RESERVATION
                    + " WHERE (?::text IS NULL OR r.status = ?) ORDER BY r.start_time DESC LIMIT ?",
                    statusName, statusName, clamp(limit));
        } catch (SQLException e) {
            throw new SrmsException("Database error: " + e.getMessage());
        }
    }

    /** Newest bookings and cancellations first. userId = null means every user. */
    public List<ActivityDto> recentActivity(Long userId, int limit) throws SrmsException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement("""
                     SELECT r.id, res.name AS resource_name, u.full_name AS user_name, r.status, r.updated_at
                     FROM reservations r
                     JOIN resources res ON res.id = r.resource_id
                     JOIN users u ON u.id = r.user_id
                     WHERE (?::bigint IS NULL OR r.user_id = ?)
                     ORDER BY r.updated_at DESC
                     LIMIT ?""")) {
            ps.setObject(1, userId);
            ps.setObject(2, userId);
            ps.setInt(3, clamp(limit));
            try (ResultSet rs = ps.executeQuery()) {
                List<ActivityDto> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(new ActivityDto(
                            rs.getLong("id"),
                            rs.getString("resource_name"),
                            rs.getString("user_name"),
                            ReservationStatus.valueOf(rs.getString("status")),
                            rs.getObject("updated_at", OffsetDateTime.class).toInstant()));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new SrmsException("Database error: " + e.getMessage());
        }
    }

    /** True if the resource is ACTIVE and has no confirmed reservation overlapping [start, end). */
    public boolean checkAvailability(long resourceId, Instant start, Instant end) throws SrmsException {
        try (Connection c = Database.connect()) {
            try (PreparedStatement ps = c.prepareStatement("SELECT status FROM resources WHERE id = ?")) {
                ps.setLong(1, resourceId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new ResourceNotFoundException("Resource " + resourceId + " does not exist");
                    }
                    if (!"ACTIVE".equals(rs.getString(1))) {
                        return false;
                    }
                }
            }
            try (PreparedStatement ps = c.prepareStatement("""
                    SELECT count(*) FROM reservations
                    WHERE resource_id = ? AND status = 'CONFIRMED'
                      AND tstzrange(start_time, end_time) && tstzrange(?::timestamptz, ?::timestamptz)""")) {
                ps.setLong(1, resourceId);
                ps.setObject(2, toOffset(start));
                ps.setObject(3, toOffset(end));
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getLong(1) == 0;
                }
            }
        } catch (SQLException e) {
            throw new SrmsException("Database error: " + e.getMessage());
        }
    }

    /** Cancels a reservation. Users may cancel only their own; admins may cancel any. */
    public ReservationDto cancelReservation(long id, long requesterId, boolean requesterIsAdmin)
            throws SrmsException {
        try (Connection c = Database.connect()) {
            c.setAutoCommit(false);
            try {
                // Lock the row so a concurrent cancel or update waits for us.
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT user_id FROM reservations WHERE id = ? FOR UPDATE")) {
                    ps.setLong(1, id);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new ReservationNotFoundException("Reservation " + id + " does not exist");
                        }
                        if (!requesterIsAdmin && rs.getLong("user_id") != requesterId) {
                            throw new ForbiddenOperationException("You can only cancel your own reservations");
                        }
                    }
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE reservations SET status = 'CANCELLED', updated_at = now() WHERE id = ?")) {
                    ps.setLong(1, id);
                    ps.executeUpdate();
                }
                ReservationDto dto = loadById(c, id);
                c.commit();
                return dto;
            } catch (SrmsException | SQLException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new SrmsException("Database error: " + e.getMessage());
        }
    }

    private static int clamp(int limit) {
        return Math.max(1, Math.min(limit, 500));
    }

    private static ReservationDto loadById(Connection c, long id) throws SQLException {
        List<ReservationDto> found = query(c, SELECT_RESERVATION + " WHERE r.id = ?", id);
        return found.isEmpty() ? null : found.get(0);
    }

    private static List<ReservationDto> query(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<ReservationDto> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(map(rs));
                }
                return result;
            }
        }
    }

    private static ReservationDto map(ResultSet rs) throws SQLException {
        return new ReservationDto(
                rs.getLong("id"),
                rs.getLong("resource_id"),
                rs.getString("resource_name"),
                rs.getLong("user_id"),
                rs.getString("user_name"),
                rs.getObject("start_time", OffsetDateTime.class).toInstant(),
                rs.getObject("end_time", OffsetDateTime.class).toInstant(),
                ReservationStatus.valueOf(rs.getString("status")),
                rs.getString("purpose"));
    }

    private static OffsetDateTime toOffset(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}