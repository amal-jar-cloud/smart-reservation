package com.smartreservation.messaging;

import jakarta.jms.ConnectionFactory;
import jakarta.jms.Topic;
import java.util.Hashtable;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;

/**
 * JMS administered objects, found through JNDI by logical name.
 * The application never hard-codes the topic's physical address: it asks JNDI for "ReservationEventsTopic".
 */
public record JmsResources(ConnectionFactory connectionFactory, Topic topic) {

    public static final String CONNECTION_FACTORY_NAME = "ConnectionFactory";
    public static final String TOPIC_NAME = "ReservationEventsTopic";

    public static JmsResources lookup(String brokerUrl) throws NamingException {
        Hashtable<String, String> env = new Hashtable<>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, "org.apache.activemq.artemis.jndi.ActiveMQInitialContextFactory");
        // Administered objects defined as configuration: where the broker is, and the physical topic address.
        env.put("connectionFactory." + CONNECTION_FACTORY_NAME, brokerUrl);
        env.put("topic." + TOPIC_NAME, "reservation.events");

        Context context = new InitialContext(env);
        try {
            return new JmsResources(
                    (ConnectionFactory) context.lookup(CONNECTION_FACTORY_NAME),
                    (Topic) context.lookup(TOPIC_NAME));
        } finally {
            context.close();
        }
    }
}