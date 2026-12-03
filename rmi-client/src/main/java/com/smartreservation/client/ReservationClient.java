package com.smartreservation.client;

import com.smartreservation.common.dto.CreateReservationCommand;
import com.smartreservation.common.dto.ReservationDto;
import com.smartreservation.common.enums.ReservationStatus;
import com.smartreservation.common.exception.SrmsException;
import com.smartreservation.common.rmi.ReservationRemoteService;
import com.smartreservation.common.rmi.RmiNames;
import java.rmi.RemoteException;
import java.time.Instant;
import java.util.List;
import javax.naming.NamingException;

/**
 * Facade over the remote reservation service. Callers see plain Java methods, business exceptions
 * and one unchecked exception for network failures. The stub is cached, and dropped after a network
 * failure so the next call looks it up again (for example after the server restarts).
 */
public final class ReservationClient {

    @FunctionalInterface
    private interface Call<T> {
        T apply(ReservationRemoteService service) throws RemoteException, SrmsException;
    }

    private final RmiServiceLocator locator;
    private volatile ReservationRemoteService cached;

    public ReservationClient(RmiServiceLocator locator) {
        this.locator = locator;
    }

    public ReservationDto create(CreateReservationCommand command) throws SrmsException {
        return call(s -> s.createReservation(command));
    }

    public ReservationDto cancel(long reservationId, long requesterId, boolean requesterIsAdmin)
            throws SrmsException {
        return call(s -> s.cancelReservation(reservationId, requesterId, requesterIsAdmin));
    }

    public ReservationDto get(long reservationId) throws SrmsException {
        return call(s -> s.getReservation(reservationId));
    }

    public List<ReservationDto> listForUser(long userId, ReservationStatus statusOrNull) throws SrmsException {
        return call(s -> s.listUserReservations(userId, statusOrNull));
    }

    public List<ReservationDto> listForResource(long resourceId, Instant from, Instant to) throws SrmsException {
        return call(s -> s.listByResource(resourceId, from, to));
    }

    public boolean isAvailable(long resourceId, Instant start, Instant end) throws SrmsException {
        return call(s -> s.checkAvailability(resourceId, start, end));
    }

    private <T> T call(Call<T> operation) throws SrmsException {
        ReservationRemoteService service = stub();
        try {
            return operation.apply(service);
        } catch (RemoteException e) {
            cached = null;
            throw new RemoteServiceUnavailableException("Reservation service is unavailable", e);
        }
    }

    private ReservationRemoteService stub() {
        ReservationRemoteService service = cached;
        if (service == null) {
            try {
                service = locator.lookup(RmiNames.RESERVATION_SERVICE, ReservationRemoteService.class);
                cached = service;
            } catch (NamingException e) {
                throw new RemoteServiceUnavailableException(
                        "Reservation service is not bound in the RMI registry", e);
            }
        }
        return service;
    }
}