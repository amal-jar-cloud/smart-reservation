package com.smartreservation.client;

import com.smartreservation.common.dto.ActivityDto;
import com.smartreservation.common.dto.CreateReservationCommand;
import com.smartreservation.common.dto.ReservationDto;
import com.smartreservation.common.enums.ReservationStatus;
import com.smartreservation.common.exception.SrmsException;
import com.smartreservation.common.rmi.ReservationRemoteService;
import com.smartreservation.common.rmi.RmiNames;
import java.time.Instant;
import java.util.List;

/** Facade over the remote reservation service. Network failures become RemoteServiceUnavailableException. */
public final class ReservationClient {

    private final RemoteStub<ReservationRemoteService> stub;

    public ReservationClient(RmiServiceLocator locator) {
        this.stub = new RemoteStub<>(locator, RmiNames.RESERVATION_SERVICE, ReservationRemoteService.class);
    }

    public ReservationDto create(CreateReservationCommand command) throws SrmsException {
        return stub.call(s -> s.createReservation(command));
    }

    public ReservationDto cancel(long reservationId, long requesterId, boolean requesterIsAdmin)
            throws SrmsException {
        return stub.call(s -> s.cancelReservation(reservationId, requesterId, requesterIsAdmin));
    }

    public ReservationDto get(long reservationId) throws SrmsException {
        return stub.call(s -> s.getReservation(reservationId));
    }

    public List<ReservationDto> listForUser(long userId, ReservationStatus statusOrNull) throws SrmsException {
        return stub.call(s -> s.listUserReservations(userId, statusOrNull));
    }

    public List<ReservationDto> listForResource(long resourceId, Instant from, Instant to) throws SrmsException {
        return stub.call(s -> s.listByResource(resourceId, from, to));
    }

    public boolean isAvailable(long resourceId, Instant start, Instant end) throws SrmsException {
        return stub.call(s -> s.checkAvailability(resourceId, start, end));
    }

    public int freeSeats(long resourceId, Instant start, Instant end) throws SrmsException {
        return stub.call(s -> s.freeSeats(resourceId, start, end));
    }

    public List<ReservationDto> listAll(ReservationStatus statusOrNull, int limit) throws SrmsException {
        return stub.call(s -> s.listAll(statusOrNull, limit));
    }

    public List<ActivityDto> recentActivity(Long userIdOrNull, int limit) throws SrmsException {
        return stub.call(s -> s.recentActivity(userIdOrNull, limit));
    }
}