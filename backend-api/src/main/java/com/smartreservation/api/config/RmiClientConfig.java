package com.smartreservation.api.config;

import com.smartreservation.client.ReservationClient;
import com.smartreservation.client.RmiServiceLocator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Creates the RMI facades. No lookup happens here, so the gateway starts even if rmi-server is down. */
@Configuration
public class RmiClientConfig {

    @Bean
    ReservationClient reservationClient(@Value("${srms.rmi.host}") String host,
                                        @Value("${srms.rmi.port}") int port) {
        return new ReservationClient(new RmiServiceLocator(host, port));
    }
}