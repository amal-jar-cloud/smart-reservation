package com.smartreservation.common;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.smartreservation.common.rmi.HealthRemoteService;
import com.smartreservation.common.rmi.NotificationRemoteService;
import com.smartreservation.common.rmi.ReservationRemoteService;
import com.smartreservation.common.rmi.ResourceRemoteService;
import com.smartreservation.common.rmi.UserRemoteService;
import java.lang.reflect.Method;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/** RMI rule: a remote interface extends Remote and EVERY method declares RemoteException. */
class RemoteContractTest {

    private static final List<Class<?>> REMOTE_INTERFACES = List.of(
            ReservationRemoteService.class,
            ResourceRemoteService.class,
            UserRemoteService.class,
            NotificationRemoteService.class,
            HealthRemoteService.class);

    @Test
    void everyRemoteInterfaceExtendsRemote() {
        for (Class<?> type : REMOTE_INTERFACES) {
            assertTrue(Remote.class.isAssignableFrom(type), type.getSimpleName() + " must extend Remote");
        }
    }

    @Test
    void everyRemoteMethodDeclaresRemoteException() {
        for (Class<?> type : REMOTE_INTERFACES) {
            for (Method method : type.getMethods()) {
                assertTrue(
                        Arrays.asList(method.getExceptionTypes()).contains(RemoteException.class),
                        type.getSimpleName() + "." + method.getName() + " must declare RemoteException");
            }
        }
    }
}