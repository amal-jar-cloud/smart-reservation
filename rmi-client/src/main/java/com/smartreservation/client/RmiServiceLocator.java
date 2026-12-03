package com.smartreservation.client;

import java.util.Hashtable;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;

/** JNDI lookup of RMI services in a registry at host:port. Each lookup opens and closes its own context. */
public final class RmiServiceLocator {

    private final Hashtable<String, String> env = new Hashtable<>();

    public RmiServiceLocator(String host, int port) {
        env.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.rmi.registry.RegistryContextFactory");
        env.put(Context.PROVIDER_URL, "rmi://" + host + ":" + port);
    }

    public <T> T lookup(String name, Class<T> type) throws NamingException {
        Context context = new InitialContext(env);
        try {
            return type.cast(context.lookup(name));
        } finally {
            context.close();
        }
    }
}