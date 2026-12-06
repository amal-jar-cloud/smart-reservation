package com.smartreservation.api.controller;

import com.smartreservation.api.dto.BookingView;
import com.smartreservation.api.dto.CreateReservationRequest;
import com.smartreservation.api.security.AuthenticatedUser;
import com.smartreservation.client.ReservationClient;
import com.smartreservation.common.dto.CreateReservationCommand;
import com.smartreservation.common.dto.ReservationDto;
import com.smartreservation.common.enums.ReservationStatus;
import com.smartreservation.common.exception.ForbiddenOperationException;
import com.smartreservation.common.exception.SrmsException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Who is acting always comes from the token. Users see and cancel only their own reservations;
 * admins can act on any. Availability is public, so anyone can check a slot before logging in.
 */
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    /** Answer to GET /availability. */
    public record AvailabilityResponse(long resourceId, Instant start, Instant end, boolean available) {
    }

    private final ReservationClient reservations;

    public ReservationController(ReservationClient reservations) {
        this.reservations = reservations;
    }

    @PostMapping
    public ResponseEntity<ReservationDto> create(@Valid @RequestBody CreateReservationRequest request,
                                                 HttpServletRequest http) throws SrmsException {
        AuthenticatedUser user = AuthenticatedUser.from(http);
        ReservationDto created = reservations.create(new CreateReservationCommand(
                user.userId(), request.resourceId(), request.startTime(), request.endTime(), request.purpose(),
                seatsOrDefault(request.seats())));
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}")
    public ReservationDto get(@PathVariable long id, HttpServletRequest http) throws SrmsException {
        AuthenticatedUser user = AuthenticatedUser.from(http);
        ReservationDto dto = reservations.get(id);
        if (!user.isAdmin() && dto.userId() != user.userId()) {
            throw new ForbiddenOperationException("You can only view your own reservations");
        }
        return dto;
    }

    @DeleteMapping("/{id}")
    public ReservationDto cancel(@PathVariable long id, HttpServletRequest http) throws SrmsException {
        AuthenticatedUser user = AuthenticatedUser.from(http);
        return reservations.cancel(id, user.userId(), user.isAdmin());
    }

    /** Answer to GET /free-seats. */
    public record FreeSeatsResponse(long resourceId, Instant start, Instant end, int freeSeats) {
    }

    /** Seats still free for a period. Public, like availability. */
    @GetMapping("/free-seats")
    public FreeSeatsResponse freeSeats(@RequestParam long resourceId,
                                       @RequestParam Instant start,
                                       @RequestParam Instant end) throws SrmsException {
        return new FreeSeatsResponse(resourceId, start, end, reservations.freeSeats(resourceId, start, end));
    }

    private static int seatsOrDefault(Integer seats) {
        return seats == null ? 1 : seats;
    }

    @GetMapping("/availability")
    public AvailabilityResponse availability(@RequestParam long resourceId,
                                             @RequestParam Instant start,
                                             @RequestParam Instant end) throws SrmsException {
        return new AvailabilityResponse(resourceId, start, end,
                reservations.isAvailable(resourceId, start, end));
    }

    @GetMapping("/mine")
    public List<ReservationDto> mine(@RequestParam(required = false) ReservationStatus status,
                                     HttpServletRequest http) throws SrmsException {
        return reservations.listForUser(AuthenticatedUser.from(http).userId(), status);
    }

    /** Confirmed bookings of one resource in a period. Names and purposes are hidden from other users. */
    @GetMapping("/by-resource/{resourceId}")
    public List<BookingView> forResource(@PathVariable long resourceId,
                                         @RequestParam Instant from,
                                         @RequestParam Instant to,
                                         HttpServletRequest http) throws SrmsException {
        AuthenticatedUser viewer = AuthenticatedUser.from(http);
        return reservations.listForResource(resourceId, from, to).stream()
                .map(d -> BookingView.of(d, viewer))
                .toList();
    }
}