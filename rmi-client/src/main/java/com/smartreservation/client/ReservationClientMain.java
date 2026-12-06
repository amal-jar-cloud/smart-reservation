package com.smartreservation.client;

import com.smartreservation.common.dto.CreateReservationCommand;
import com.smartreservation.common.dto.ReservationDto;
import com.smartreservation.common.exception.ReservationConflictException;
import com.smartreservation.common.exception.SrmsException;
import com.smartreservation.common.rmi.ReservationRemoteService;
import com.smartreservation.common.rmi.RmiNames;
import java.rmi.RemoteException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Hashtable;
import javax.naming.Context;
import javax.naming.InitialContext;

/**
 * Remote client: finds the service through JNDI, books a slot, then tries to book the same slot again.
 * Usage: ReservationClientMain <userId> <resourceId> <hoursFromNow>
 */
public final class ReservationClientMain {

    private ReservationClientMain() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 3) {
            System.err.println("Usage: ReservationClientMain <userId> <resourceId> <hoursFromNow>");
            return;
        }
        long userId = Long.parseLong(args[0]);
        long resourceId = Long.parseLong(args[1]);
        int hoursFromNow = Integer.parseInt(args[2]);

        String host = System.getProperty("rmi.host", "localhost");
        int port = Integer.getInteger("rmi.registry.port", 1099);

        Hashtable<String, String> env = new Hashtable<>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.rmi.registry.RegistryContextFactory");
        env.put(Context.PROVIDER_URL, "rmi://" + host + ":" + port);

        Instant start = Instant.now().plus(hoursFromNow, ChronoUnit.HOURS).truncatedTo(ChronoUnit.MINUTES);
        Instant end = start.plus(1, ChronoUnit.HOURS);

        Context context = new InitialContext(env);
        try {
            ReservationRemoteService service =
                    (ReservationRemoteService) context.lookup(RmiNames.RESERVATION_SERVICE);

            System.out.println("Available before booking: "
                    + service.checkAvailability(resourceId, start, end));

            CreateReservationCommand command =
                    new CreateReservationCommand(userId, resourceId, start, end, "Booked via RMI client", 1);

            ReservationDto first = service.createReservation(command);
            System.out.println("Created reservation #" + first.id() + " at " + first.startTime());

            System.out.println("Available after booking: "
                    + service.checkAvailability(resourceId, start, end));

            try {
                service.createReservation(command);
                System.out.println("UNEXPECTED: second booking of the same slot succeeded");
            } catch (ReservationConflictException e) {
                System.out.println("Second booking rejected as expected: " + e.getMessage());
            }
        } catch (SrmsException e) {
            System.out.println("Business error: " + e.getMessage());
        } catch (RemoteException e) {
            System.err.println("RMI call failed: " + e);
        } finally {
            context.close();
        }
    }
}