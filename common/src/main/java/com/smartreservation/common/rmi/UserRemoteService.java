package com.smartreservation.common.rmi;

import com.smartreservation.common.dto.RegisterUserCommand;
import com.smartreservation.common.dto.UserCredentialsDto;
import com.smartreservation.common.dto.UserDto;
import com.smartreservation.common.exception.SrmsException;
import java.rmi.Remote;
import java.rmi.RemoteException;

public interface UserRemoteService extends Remote {

    UserDto register(RegisterUserCommand command) throws RemoteException, SrmsException;

    UserCredentialsDto findCredentialsByEmail(String email) throws RemoteException, SrmsException;

    UserDto getById(long userId) throws RemoteException, SrmsException;
}