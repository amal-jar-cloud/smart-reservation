package com.smartreservation.common.rmi;

/** Logical names under which remote objects are bound in, and looked up from, the RMI registry (JNDI). */
public final class RmiNames {

    public static final String RESERVATION_SERVICE = "ReservationService";
    public static final String RESOURCE_SERVICE = "ResourceService";
    public static final String USER_SERVICE = "UserService";
    public static final String NOTIFICATION_SERVICE = "NotificationService";
    public static final String HEALTH_SERVICE = "HealthService";

    private RmiNames() {
    }
}