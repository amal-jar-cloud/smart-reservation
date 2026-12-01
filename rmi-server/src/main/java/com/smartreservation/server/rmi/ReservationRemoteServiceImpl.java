package com.smartreservation.server.rmi;

import com.smartreservation.common.dto.CreateReservationCommand;
import com.smartreservation.common.dto.ReservationDto;
import com.smartreservation.common.dto.UpdateReservationCommand;
import com.smartreservation.common.enums.ReservationStatus;
import com.smartreservation.common.exception.SrmsException;
import com.smartreservation.common.rmi.ReservationRemoteService;
import com.smartreservation.server.service.ReservationQueryService;
import com.smartreservation.server.service.ReservationService;
import java.rmi.RemoteException;
import java.time.Instant;
import java.util.List;

/**
 * Thin RMI adapter: it only forwards to the services and adds no business logic.
 * Remote calls run on RMI worker threads concurrently. Both services keep no mutable state.
 */
public class ReservationRemoteServiceImpl implements ReservationRemoteService {

    private final ReservationService booking = new ReservationService();
    private final ReservationQueryService queries = new ReservationQueryService();

    @Override
    public ReservationDto createReservation(CreateReservationCommand command) throws SrmsException {
        return booking.createReservation(command);
    }

    @Override
    public ReservationDto updateReservation(UpdateReservationCommand command) throws SrmsException {
        throw new SrmsException("Updating reservations is added in a later phase");
    }

    @Override
    public ReservationDto cancelReservation(long reservationId, long requesterId, boolean requesterIsAdmin)
            throws SrmsException {
        return queries.cancelReservation(reservationId, requesterId, requesterIsAdmin);
    }

    @Override
    public ReservationDto getReservation(long reservationId) throws SrmsException {
        return queries.getReservation(reservationId);
    }

    @Override
    public List<ReservationDto> listUserReservations(long userId, ReservationStatus statusOrNull)
            throws SrmsException {
        return queries.listUserReservations(userId, statusOrNull);
    }

    @Override
    public List<ReservationDto> listByResource(long resourceId, Instant from, Instant to) throws SrmsException {
        return queries.listByResource(resourceId, from, to);
    }

    @Override
    public List<ReservationDto> listBetween(Instant from, Instant to) throws RemoteException {
        try {
            return queries.listBetween(from, to);
        } catch (SrmsException e) {
            throw new RemoteException(e.getMessage(), e);
        }
    }

    @Override
    public boolean checkAvailability(long resourceId, Instant start, Instant end) throws SrmsException {
        return queries.checkAvailability(resourceId, start, end);
    }
}