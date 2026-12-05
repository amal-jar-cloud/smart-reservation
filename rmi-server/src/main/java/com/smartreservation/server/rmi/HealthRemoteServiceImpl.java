package com.smartreservation.server.rmi;

import com.smartreservation.common.rmi.HealthRemoteService;

/** Remote object. Each call runs in an RMI worker thread, so real implementations must be thread-safe. */
public class HealthRemoteServiceImpl implements HealthRemoteService {

    @Override
    public String ping() {
        return "pong from server pid " + ProcessHandle.current().pid()
                + " on thread " + Thread.currentThread().getName();
    }
}