package com.smartreservation.messaging;

import com.smartreservation.common.event.ReservationEvent;
import jakarta.jms.Connection;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.JMSException;
import jakarta.jms.MessageConsumer;
import jakarta.jms.ObjectMessage;
import jakarta.jms.Session;
import jakarta.jms.Topic;
import java.util.function.Consumer;

/**
 * Durable subscriber. The broker stores events for this named subscription while the subscriber
 * is offline, and delivers them when it reconnects. A JMS client ID may be used by one connection at a time.
 */
public final class ReservationEventSubscriber implements AutoCloseable {

    private final Connection connection;
    private final Session session;
    private final MessageConsumer consumer;

    public ReservationEventSubscriber(JmsResources resources, String user, String password,
                                      String clientId, String subscriptionName) throws JMSException {
        this.connection = resources.connectionFactory().createConnection(user, password);
        this.connection.setClientID(clientId);
        this.session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);
        Topic topic = resources.topic();
        this.consumer = session.createDurableSubscriber(topic, subscriptionName);
    }

    /** Delivers each event on a broker thread. The handler must be thread-safe. */
    public void listen(Consumer<ReservationEvent> handler) throws JMSException {
        consumer.setMessageListener(message -> {
            try {
                if (message instanceof ObjectMessage objectMessage
                        && objectMessage.getObject() instanceof ReservationEvent event) {
                    handler.accept(event);
                }
            } catch (JMSException e) {
                System.err.println("Could not read event: " + e.getMessage());
            }
        });
        connection.start();
    }

    @Override
    public void close() throws JMSException {
        consumer.close();
        session.close();
        connection.close();
    }
}