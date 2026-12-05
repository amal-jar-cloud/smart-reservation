package com.smartreservation.client;

import com.smartreservation.common.rmi.HealthRemoteService;
import com.smartreservation.common.rmi.RmiNames;
import java.rmi.RemoteException;
import java.util.Hashtable;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;

/** Phase 3 spike: finds the remote object through JNDI and calls it. */
public final class PingClientMain {

    private PingClientMain() {
    }

    public static void main(String[] args) {
        String host = System.getProperty("rmi.host", "localhost");
        int port = Integer.getInteger("rmi.registry.port", 1099);

        // JNDI configuration: WHICH naming service to use and WHERE it is.
        Hashtable<String, String> env = new Hashtable<>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.rmi.registry.RegistryContextFactory");
        env.put(Context.PROVIDER_URL, "rmi://" + host + ":" + port);

        try {
            Context context = new InitialContext(env);
            // The code only knows a logical name, never a port or an object address.
            HealthRemoteService health = (HealthRemoteService) context.lookup(RmiNames.HEALTH_SERVICE);
            System.out.println("JNDI lookup OK -> " + health.ping());
            context.close();
        } catch (NamingException e) {
            System.err.println("JNDI lookup failed (is the server running?): " + e);
        } catch (RemoteException e) {
            System.err.println("RMI call failed: " + e);
        }
    }
}