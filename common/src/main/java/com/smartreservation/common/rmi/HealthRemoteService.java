package com.smartreservation.common.rmi;

import java.rmi.Remote;
import java.rmi.RemoteException;

public interface HealthRemoteService extends Remote {

    /** Returns "pong". Used to check that the server is reachable. */
    String ping() throws RemoteException;
}