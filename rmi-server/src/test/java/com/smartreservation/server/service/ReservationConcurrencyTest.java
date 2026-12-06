package com.smartreservation.server.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.smartreservation.common.dto.CreateReservationCommand;
import com.smartreservation.common.exception.ReservationConflictException;
import com.smartreservation.server.db.Database;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Needs the PostgreSQL container running. Without it, the tests are skipped, not failed. */
class ReservationConcurrencyTest {

    private final ReservationService service = new ReservationService();
    private long userId;
    private long resourceId;

    @BeforeEach
    void setUp() throws SQLException {
        try {
            Database.initSchema();
        } catch (Exception e) {
            assumeTrue(false, "PostgreSQL not reachable, skipping: " + e.getMessage());
        }
        userId = insertReturningId(
                "INSERT INTO users (email, password_hash, full_name) VALUES (?, 'x', 'Test User') RETURNING id",
                UUID.randomUUID() + "@test.local");
        // Capacity 1: the 20-threads-one-winner proof needs a single seat.
        resourceId = insertResource(1);
    }

    @AfterEach
    void tearDown() throws SQLException {
        if (resourceId == 0) {
            return;
        }
        execute("DELETE FROM reservations WHERE resource_id = ?", resourceId);
        execute("DELETE FROM resources WHERE id = ?", resourceId);
        execute("DELETE FROM users WHERE id = ?", userId);
    }

    @Test
    void twentyConcurrentBookingsOfOneSingleSeatLeaveExactlyOneWinner() throws Exception {
        Instant start = Instant.now().plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES);
        Instant end = start.plus(1, ChronoUnit.HOURS);
        int threads = 20;

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch startGate = new CountDownLatch(1);
        AtomicInteger winners = new AtomicInteger();
        AtomicInteger conflicts = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();

        try {
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    startGate.await(); // all threads fire at the same moment
                    try {
                        service.createReservation(
                                new CreateReservationCommand(userId, resourceId, start, end, "load test", 1));
                        winners.incrementAndGet();
                    } catch (ReservationConflictException e) {
                        conflicts.incrementAndGet();
                    }
                    return null;
                }));
            }
            startGate.countDown();
            for (Future<?> f : futures) {
                f.get(60, TimeUnit.SECONDS); // rethrows any unexpected error from a worker
            }
        } finally {
            pool.shutdownNow();
        }

        assertEquals(1, winners.get(), "exactly one booking must succeed");
        assertEquals(threads - 1, conflicts.get(), "all other bookings must be rejected as conflicts");
    }

    @Test
    void backToBackReservationsAreAllowed() throws Exception {
        Instant t = Instant.now().plus(2, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES);
        service.createReservation(
                new CreateReservationCommand(userId, resourceId, t, t.plus(1, ChronoUnit.HOURS), "first", 1));
        service.createReservation(
                new CreateReservationCommand(userId, resourceId, t.plus(1, ChronoUnit.HOURS),
                        t.plus(2, ChronoUnit.HOURS), "second", 1));
    }

    @Test
    void seatsAreSharedUpToCapacity() throws Exception {
        long shared = insertResource(3);
        try {
            Instant t = Instant.now().plus(3, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES);
            Instant end = t.plus(1, ChronoUnit.HOURS);

            service.createReservation(new CreateReservationCommand(userId, shared, t, end, "two seats", 2));

            ReservationConflictException refused = null;
            try {
                service.createReservation(new CreateReservationCommand(userId, shared, t, end, "two more", 2));
            } catch (ReservationConflictException e) {
                refused = e;
            }
            assertEquals(true, refused != null, "2 of 3 seats are taken, so a 2-seat booking must be refused");

            service.createReservation(new CreateReservationCommand(userId, shared, t, end, "last seat", 1));
            assertEquals(0, service.freeSeats(shared, t, end), "all 3 seats are now taken");
        } finally {
            execute("DELETE FROM reservations WHERE resource_id = ?", shared);
            execute("DELETE FROM resources WHERE id = ?", shared);
        }
    }

    private static long insertResource(int capacity) throws SQLException {
        return insertReturningId(
                "INSERT INTO resources (name, type, location, capacity) VALUES (?, 'OTHER', 'Lab', " + capacity
                        + ") RETURNING id",
                "Test room " + UUID.randomUUID());
    }

    private static long insertReturningId(String sql, Object... params) throws SQLException {
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private static void execute(String sql, long id) throws SQLException {
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }
}