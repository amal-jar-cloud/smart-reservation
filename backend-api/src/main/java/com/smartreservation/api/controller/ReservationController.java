package com.smartreservation.api.controller;

import com.smartreservation.api.dto.CreateReservationRequest;
import com.smartreservation.client.ReservationClient;
import com.smartreservation.common.dto.CreateReservationCommand;
import com.smartreservation.common.dto.ReservationDto;
import com.smartreservation.common.enums.ReservationStatus;
import com.smartreservation.common.exception.SrmsException;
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
    public ResponseEntity<ReservationDto> create(@RequestBody CreateReservationRequest request)
            throws SrmsException {
        ReservationDto created = reservations.create(new CreateReservationCommand(
                request.userId(), request.resourceId(), request.startTime(), request.endTime(), request.purpose()));
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}")
    public ReservationDto get(@PathVariable long id) throws SrmsException {
        return reservations.get(id);
    }

    @DeleteMapping("/{id}")
    public ReservationDto cancel(@PathVariable long id,
                                 @RequestParam long userId,
                                 @RequestParam(defaultValue = "false") boolean admin) throws SrmsException {
        return reservations.cancel(id, userId, admin);
    }

    @GetMapping("/availability")
    public AvailabilityResponse availability(@RequestParam long resourceId,
                                             @RequestParam Instant start,
                                             @RequestParam Instant end) throws SrmsException {
        return new AvailabilityResponse(resourceId, start, end,
                reservations.isAvailable(resourceId, start, end));
    }

    @GetMapping("/users/{userId}")
    public List<ReservationDto> forUser(@PathVariable long userId,
                                        @RequestParam(required = false) ReservationStatus status)
            throws SrmsException {
        return reservations.listForUser(userId, status);
    }

    @GetMapping("/by-resource/{resourceId}")
    public List<ReservationDto> forResource(@PathVariable long resourceId,
                                            @RequestParam Instant from,
                                            @RequestParam Instant to) throws SrmsException {
        return reservations.listForResource(resourceId, from, to);
    }
}