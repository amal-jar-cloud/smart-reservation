package com.smartreservation.api.config;

import com.smartreservation.client.ReservationClient;
import com.smartreservation.client.ResourceClient;
import com.smartreservation.client.RmiServiceLocator;
import com.smartreservation.client.UserClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Creates the RMI facades. No lookup happens here, so the gateway starts even if rmi-server is down. */
@Configuration
public class RmiClientConfig {

    @Bean
    RmiServiceLocator rmiServiceLocator(@Value("${srms.rmi.host}") String host,
                                        @Value("${srms.rmi.port}") int port) {
        return new RmiServiceLocator(host, port);
    }

    @Bean
    ReservationClient reservationClient(RmiServiceLocator locator) {
        return new ReservationClient(locator);
    }

    @Bean
    ResourceClient resourceClient(RmiServiceLocator locator) {
        return new ResourceClient(locator);
    }

    @Bean
    UserClient userClient(RmiServiceLocator locator) {
        return new UserClient(locator);
    }
}