package com.smartreservation.client;

import com.smartreservation.common.dto.RegisterUserCommand;
import com.smartreservation.common.dto.UserCredentialsDto;
import com.smartreservation.common.dto.UserDto;
import com.smartreservation.common.exception.SrmsException;
import com.smartreservation.common.rmi.RmiNames;
import com.smartreservation.common.rmi.UserRemoteService;

/** Facade over the remote user service. */
public final class UserClient {

    private final RemoteStub<UserRemoteService> stub;

    public UserClient(RmiServiceLocator locator) {
        this.stub = new RemoteStub<>(locator, RmiNames.USER_SERVICE, UserRemoteService.class);
    }

    public UserDto register(RegisterUserCommand command) throws SrmsException {
        return stub.call(s -> s.register(command));
    }

    public UserCredentialsDto findCredentialsByEmail(String email) throws SrmsException {
        return stub.call(s -> s.findCredentialsByEmail(email));
    }

    public UserDto getById(long userId) throws SrmsException {
        return stub.call(s -> s.getById(userId));
    }
}