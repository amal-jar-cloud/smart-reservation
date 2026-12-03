package com.smartreservation.notification;

import com.smartreservation.common.event.ReservationEvent;
import com.smartreservation.messaging.JmsResources;
import com.smartreservation.messaging.ReservationEventSubscriber;

/**
 * Asynchronous consumer. It never talks to the RMI server. It receives events from the topic
 * through a durable subscription, so events published while it was offline are delivered on restart.
 */
public final class NotificationServiceMain {

    private NotificationServiceMain() {
    }

    public static void main(String[] args) throws Exception {
        JmsResources jms = JmsResources.lookup(env("SRMS_ARTEMIS_URL", "tcp://127.0.0.1:61616"));

        try (ReservationEventSubscriber subscriber = new ReservationEventSubscriber(
                jms,
                env("SRMS_ARTEMIS_USER", "srms"),
                env("SRMS_ARTEMIS_PASSWORD", "change_me_artemis"),
                "notification-service",
                "notification-service-sub")) {

            subscriber.listen(event -> System.out.println(compose(event)));
            System.out.println("Listening on durable subscription 'notification-service-sub'. Stop with the red square.");
            Thread.currentThread().join();
        }
    }

    /** Turns an event into the text a user would see. Email delivery is simulated later. */
    static String compose(ReservationEvent e) {
        return "NOTIFY [" + e.eventType() + "] user " + e.userId()
                + ": reservation #" + e.reservationId()
                + " for " + e.resourceName()
                + " from " + e.startTime() + " to " + e.endTime()
                + " (event " + e.eventId() + ")";
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}