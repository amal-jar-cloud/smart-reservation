package com.smartreservation.server;

import com.smartreservation.common.rmi.HealthRemoteService;
import com.smartreservation.common.rmi.ReservationRemoteService;
import com.smartreservation.common.rmi.RmiNames;
import com.smartreservation.server.db.Database;
import com.smartreservation.server.rmi.HealthRemoteServiceImpl;
import com.smartreservation.server.rmi.ReservationRemoteServiceImpl;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

/** Starts the registry, creates the database schema, and binds the health and reservation services. */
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

        HealthRemoteServiceImpl healthImpl = new HealthRemoteServiceImpl();
        ReservationRemoteServiceImpl reservationImpl = new ReservationRemoteServiceImpl();

        Registry registry = LocateRegistry.createRegistry(registryPort);
        HealthRemoteService healthStub =
                (HealthRemoteService) UnicastRemoteObject.exportObject(healthImpl, exportPort);
        ReservationRemoteService reservationStub =
                (ReservationRemoteService) UnicastRemoteObject.exportObject(reservationImpl, exportPort);

        registry.rebind(RmiNames.HEALTH_SERVICE, healthStub);
        registry.rebind(RmiNames.RESERVATION_SERVICE, reservationStub);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                registry.unbind(RmiNames.HEALTH_SERVICE);
                registry.unbind(RmiNames.RESERVATION_SERVICE);
                UnicastRemoteObject.unexportObject(healthImpl, true);
                UnicastRemoteObject.unexportObject(reservationImpl, true);
                UnicastRemoteObject.unexportObject(registry, true);
            } catch (Exception ignored) {
                // shutting down anyway
            }
        }));

        System.out.println("RMI registry on port " + registryPort + ", objects exported on port " + exportPort);
        System.out.println("Bound '" + RmiNames.HEALTH_SERVICE + "' and '" + RmiNames.RESERVATION_SERVICE + "'.");
        Thread.currentThread().join();
    }
}