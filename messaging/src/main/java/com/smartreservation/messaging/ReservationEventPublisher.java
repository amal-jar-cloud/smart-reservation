package com.smartreservation.messaging;

import com.smartreservation.common.event.ReservationEvent;
import jakarta.jms.Connection;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.DeliveryMode;
import jakarta.jms.JMSException;
import jakarta.jms.MessageProducer;
import jakarta.jms.ObjectMessage;
import jakarta.jms.Session;
import jakarta.jms.Topic;

/**
 * Publishes reservation events to the topic. Sending is asynchronous for the caller: the RMI call
 * does not wait for subscribers. A failure is logged and does not undo the booking.
 */
public final class ReservationEventPublisher {

    private final ConnectionFactory connectionFactory;
    private final Topic topic;
    private final String user;
    private final String password;

    public ReservationEventPublisher(JmsResources resources, String user, String password) {
        this.connectionFactory = resources.connectionFactory();
        this.topic = resources.topic();
        this.user = user;
        this.password = password;
    }

    /** Opens a short-lived connection per event: simple and safe, at the cost of some speed. */
    public void publish(ReservationEvent event) {
        try (Connection connection = connectionFactory.createConnection(user, password)) {
            Session session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);
            MessageProducer producer = session.createProducer(topic);
            producer.setDeliveryMode(DeliveryMode.PERSISTENT);

            ObjectMessage message = session.createObjectMessage(event);
            message.setStringProperty("eventType", event.eventType().name());
            message.setLongProperty("userId", event.userId());
            producer.send(message);
        } catch (JMSException e) {
            System.err.println("WARNING: event " + event.eventType() + " for reservation "
                    + event.reservationId() + " was not published: " + e.getMessage());
        }
    }
}