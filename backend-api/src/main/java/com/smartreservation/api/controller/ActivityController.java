package com.smartreservation.api.controller;

import com.smartreservation.api.security.AuthenticatedUser;
import com.smartreservation.client.ReservationClient;
import com.smartreservation.common.dto.ActivityDto;
import com.smartreservation.common.exception.SrmsException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Recent bookings and cancellations. Users see their own, administrators see everyone's. */
@RestController
@RequestMapping("/api/activity")
public class ActivityController {

    private final ReservationClient reservations;

    public ActivityController(ReservationClient reservations) {
        this.reservations = reservations;
    }

    @GetMapping
    public List<ActivityDto> recent(@RequestParam(defaultValue = "10") int limit,
                                    HttpServletRequest http) throws SrmsException {
        AuthenticatedUser user = AuthenticatedUser.from(http);
        Long scope = user.isAdmin() ? null : Long.valueOf(user.userId());
        return reservations.recentActivity(scope, limit);
    }
}