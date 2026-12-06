package com.smartreservation.api.controller;

import com.smartreservation.api.security.AuthenticatedUser;
import com.smartreservation.client.ReservationClient;
import com.smartreservation.common.dto.ReservationDto;
import com.smartreservation.common.enums.ReservationStatus;
import com.smartreservation.common.exception.SrmsException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Administrator-only views. The role is read from the verified token, never from the request. */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final ReservationClient reservations;

    public AdminController(ReservationClient reservations) {
        this.reservations = reservations;
    }

    @GetMapping("/reservations")
    public List<ReservationDto> allReservations(@RequestParam(required = false) ReservationStatus status,
                                                @RequestParam(defaultValue = "100") int limit,
                                                HttpServletRequest http) throws SrmsException {
        AuthenticatedUser.from(http).requireAdmin();
        return reservations.listAll(status, limit);
    }
}