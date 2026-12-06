package com.smartreservation.server.rmi;

import com.smartreservation.common.dto.ActivityDto;
import com.smartreservation.common.dto.CreateReservationCommand;
import com.smartreservation.common.dto.ReservationDto;
import com.smartreservation.common.dto.UpdateReservationCommand;
import com.smartreservation.common.enums.EventType;
import com.smartreservation.common.enums.ReservationStatus;
import com.smartreservation.common.event.ReservationEvent;
import com.smartreservation.common.exception.SrmsException;
import com.smartreservation.common.rmi.ReservationRemoteService;
import com.smartreservation.messaging.ReservationEventPublisher;
import com.smartreservation.server.service.ReservationQueryService;
import com.smartreservation.server.service.ReservationService;
import java.rmi.RemoteException;
import java.time.Instant;
import java.util.List;

/**
 * RMI adapter. It publishes an event only AFTER the service returns, which means the database
 * transaction has already committed. Remote calls run concurrently, and nothing here is mutable.
 */
public class ReservationRemoteServiceImpl implements ReservationRemoteService {

    private final ReservationService booking = new ReservationService();
    private final ReservationQueryService queries = new ReservationQueryService();
    private final ReservationEventPublisher publisher;

    public ReservationRemoteServiceImpl(ReservationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public ReservationDto createReservation(CreateReservationCommand command) throws SrmsException {
        ReservationDto created = booking.createReservation(command);
        publisher.publish(ReservationEvent.of(EventType.RESERVATION_CREATED, created));
        return created;
    }

    @Override
    public ReservationDto updateReservation(UpdateReservationCommand command) throws SrmsException {
        throw new SrmsException("Updating reservations is added in a later phase");
    }

    @Override
    public ReservationDto cancelReservation(long reservationId, long requesterId, boolean requesterIsAdmin)
            throws SrmsException {
        ReservationDto cancelled = queries.cancelReservation(reservationId, requesterId, requesterIsAdmin);
        publisher.publish(ReservationEvent.of(EventType.RESERVATION_CANCELLED, cancelled));
        return cancelled;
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
        return booking.freeSeats(resourceId, start, end) > 0;
    }

    @Override
    public int freeSeats(long resourceId, Instant start, Instant end) throws SrmsException {
        return booking.freeSeats(resourceId, start, end);
    }

    @Override
    public List<ReservationDto> listAll(ReservationStatus statusOrNull, int limit) throws SrmsException {
        return queries.listAll(statusOrNull, limit);
    }

    @Override
    public List<ActivityDto> recentActivity(Long userIdOrNull, int limit) throws SrmsException {
        return queries.recentActivity(userIdOrNull, limit);
    }
}