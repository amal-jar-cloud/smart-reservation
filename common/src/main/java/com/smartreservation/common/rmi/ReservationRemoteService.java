package com.smartreservation.common.rmi;

import com.smartreservation.common.dto.ActivityDto;
import com.smartreservation.common.dto.CreateReservationCommand;
import com.smartreservation.common.dto.ReservationDto;
import com.smartreservation.common.dto.UpdateReservationCommand;
import com.smartreservation.common.enums.ReservationStatus;
import com.smartreservation.common.exception.SrmsException;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.time.Instant;
import java.util.List;

/**
 * Remote contract of the reservation domain.
 * Business failures arrive as subclasses of SrmsException (for example ReservationConflictException).
 * Network failures arrive as RemoteException.
 */
public interface ReservationRemoteService extends Remote {

    ReservationDto createReservation(CreateReservationCommand command) throws RemoteException, SrmsException;

    ReservationDto updateReservation(UpdateReservationCommand command) throws RemoteException, SrmsException;

    ReservationDto cancelReservation(long reservationId, long requesterId, boolean requesterIsAdmin)
            throws RemoteException, SrmsException;

    ReservationDto getReservation(long reservationId) throws RemoteException, SrmsException;

    /** Reservation history of one user. statusOrNull = null returns every status. */
    List<ReservationDto> listUserReservations(long userId, ReservationStatus statusOrNull)
            throws RemoteException, SrmsException;

    /** Confirmed reservations of one resource that overlap [from, to). */
    List<ReservationDto> listByResource(long resourceId, Instant from, Instant to)
            throws RemoteException, SrmsException;

    /** Confirmed reservations of all resources that overlap [from, to). Feeds the dashboard. */
    List<ReservationDto> listBetween(Instant from, Instant to) throws RemoteException;

    /** True if the resource is ACTIVE and has no confirmed reservation overlapping [start, end). */
    boolean checkAvailability(long resourceId, Instant start, Instant end) throws RemoteException, SrmsException;

    /** Seats still free for [start, end). Zero if the resource is not ACTIVE. */
    int freeSeats(long resourceId, Instant start, Instant end) throws RemoteException, SrmsException;

    /** Every reservation of every user, newest start first. For administrators. statusOrNull = all statuses. */
    List<ReservationDto> listAll(ReservationStatus statusOrNull, int limit) throws RemoteException, SrmsException;

    /** Latest bookings and cancellations. userIdOrNull = null returns everyone's activity. */
    List<ActivityDto> recentActivity(Long userIdOrNull, int limit) throws RemoteException, SrmsException;
}