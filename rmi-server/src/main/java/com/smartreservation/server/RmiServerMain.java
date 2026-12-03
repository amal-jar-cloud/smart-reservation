package com.smartreservation.server;

import com.smartreservation.common.rmi.HealthRemoteService;
import com.smartreservation.common.rmi.ReservationRemoteService;
import com.smartreservation.common.rmi.ResourceRemoteService;
import com.smartreservation.common.rmi.RmiNames;
import com.smartreservation.common.rmi.UserRemoteService;
import com.smartreservation.messaging.JmsResources;
import com.smartreservation.messaging.ReservationEventPublisher;
import com.smartreservation.server.db.Database;
import com.smartreservation.server.rmi.HealthRemoteServiceImpl;
import com.smartreservation.server.rmi.ReservationRemoteServiceImpl;
import com.smartreservation.server.rmi.ResourceRemoteServiceImpl;
import com.smartreservation.server.rmi.UserRemoteServiceImpl;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

/** Starts the registry, the database schema, the JMS publisher, and binds all RMI services. */
public final class RmiServerMain {

    private RmiServerMain() {
    }

    public static void main(String[] args) throws Exception {
        int registryPort = Integer.getInteger("rmi.registry.port", 1099);
        int exportPort = Integer.getInteger("rmi.export.port", 1100);

        // Must be set BEFORE exporting: the address written into every stub clients receive.
        System.setProperty("java.rmi.server.hostname",
                System.getProperty("java.rmi.server.hostname", "localhost"));

        Database.initSchema();

        // JNDI lookup of the JMS resources. No network connection to the broker happens here.
        JmsResources jms = JmsResources.lookup(env("SRMS_ARTEMIS_URL", "tcp://127.0.0.1:61616"));
        ReservationEventPublisher publisher = new ReservationEventPublisher(
                jms,
                env("SRMS_ARTEMIS_USER", "srms"),
                env("SRMS_ARTEMIS_PASSWORD", "change_me_artemis"));

        HealthRemoteServiceImpl healthImpl = new HealthRemoteServiceImpl();
        ReservationRemoteServiceImpl reservationImpl = new ReservationRemoteServiceImpl(publisher);
        ResourceRemoteServiceImpl resourceImpl = new ResourceRemoteServiceImpl();
        UserRemoteServiceImpl userImpl = new UserRemoteServiceImpl();

        Registry registry = LocateRegistry.createRegistry(registryPort);

        HealthRemoteService healthStub =
                (HealthRemoteService) UnicastRemoteObject.exportObject(healthImpl, exportPort);
        ReservationRemoteService reservationStub =
                (ReservationRemoteService) UnicastRemoteObject.exportObject(reservationImpl, exportPort);
        ResourceRemoteService resourceStub =
                (ResourceRemoteService) UnicastRemoteObject.exportObject(resourceImpl, exportPort);
        UserRemoteService userStub =
                (UserRemoteService) UnicastRemoteObject.exportObject(userImpl, exportPort);

        registry.rebind(RmiNames.HEALTH_SERVICE, healthStub);
        registry.rebind(RmiNames.RESERVATION_SERVICE, reservationStub);
        registry.rebind(RmiNames.RESOURCE_SERVICE, resourceStub);
        registry.rebind(RmiNames.USER_SERVICE, userStub);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                registry.unbind(RmiNames.HEALTH_SERVICE);
                registry.unbind(RmiNames.RESERVATION_SERVICE);
                registry.unbind(RmiNames.RESOURCE_SERVICE);
                registry.unbind(RmiNames.USER_SERVICE);
                UnicastRemoteObject.unexportObject(healthImpl, true);
                UnicastRemoteObject.unexportObject(reservationImpl, true);
                UnicastRemoteObject.unexportObject(resourceImpl, true);
                UnicastRemoteObject.unexportObject(userImpl, true);
                UnicastRemoteObject.unexportObject(registry, true);
            } catch (Exception ignored) {
                // shutting down anyway
            }
        }));

        System.out.println("RMI registry on port " + registryPort + ", objects exported on port " + exportPort);
        System.out.println("Bound reservation, resource, user and health services. JMS publisher ready.");
        Thread.currentThread().join();
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}