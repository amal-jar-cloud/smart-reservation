package com.smartreservation.client;

import com.smartreservation.common.exception.SrmsException;
import java.rmi.RemoteException;
import javax.naming.NamingException;

/**
 * Caches one RMI stub. After a network failure the cache is cleared, so the next call
 * looks the service up again through JNDI (for example after the server restarts).
 */
public final class RemoteStub<T> {

    @FunctionalInterface
    public interface Call<T, R> {
        R apply(T stub) throws RemoteException, SrmsException;
    }

    private final RmiServiceLocator locator;
    private final String name;
    private final Class<T> type;
    private volatile T cached;

    public RemoteStub(RmiServiceLocator locator, String name, Class<T> type) {
        this.locator = locator;
        this.name = name;
        this.type = type;
    }

    public <R> R call(Call<T, R> operation) throws SrmsException {
        T stub = cached;
        if (stub == null) {
            stub = lookup();
        }
        try {
            return operation.apply(stub);
        } catch (RemoteException e) {
            cached = null;
            throw new RemoteServiceUnavailableException("Service '" + name + "' is unavailable", e);
        }
    }

    private T lookup() {
        try {
            T stub = locator.lookup(name, type);
            cached = stub;
            return stub;
        } catch (NamingException e) {
            throw new RemoteServiceUnavailableException("Service '" + name + "' is not bound in the registry", e);
        }
    }
}