package com.smartreservation.server;

import com.smartreservation.common.rmi.HealthRemoteService;
import com.smartreservation.common.rmi.RmiNames;
import com.smartreservation.server.rmi.HealthRemoteServiceImpl;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

/** Phase 3 spike: starts an RMI registry and binds one remote object. */
public final class RmiServerMain {

    private RmiServerMain() {
    }

    public static void main(String[] args) throws Exception {
        int registryPort = Integer.getInteger("rmi.registry.port", 1099);
        int exportPort = Integer.getInteger("rmi.export.port", 1100);

        // Address that clients are told to use when they call the stub. Must be set BEFORE exporting.
        System.setProperty("java.rmi.server.hostname",
                System.getProperty("java.rmi.server.hostname", "localhost"));

        HealthRemoteServiceImpl implementation = new HealthRemoteServiceImpl();

        // 1. The registry: a small naming service that maps names to stubs.
        Registry registry = LocateRegistry.createRegistry(registryPort);

        // 2. Export: opens a listening port (fixed, so it works through firewalls) and creates the stub.
        HealthRemoteService stub = (HealthRemoteService) UnicastRemoteObject.exportObject(implementation, exportPort);

        // 3. Bind: publish the stub under a logical name.
        registry.rebind(RmiNames.HEALTH_SERVICE, stub);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                registry.unbind(RmiNames.HEALTH_SERVICE);
                UnicastRemoteObject.unexportObject(implementation, true);
                UnicastRemoteObject.unexportObject(registry, true);
            } catch (Exception ignored) {
                // shutting down anyway
            }
        }));

        System.out.println("RMI registry on port " + registryPort + ", objects exported on port " + exportPort);
        System.out.println("Bound '" + RmiNames.HEALTH_SERVICE + "'. Waiting for clients. Stop with the red square.");
        Thread.currentThread().join();
    }
}