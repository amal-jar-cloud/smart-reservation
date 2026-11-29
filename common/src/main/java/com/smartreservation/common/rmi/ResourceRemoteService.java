package com.smartreservation.common.rmi;

import com.smartreservation.common.dto.ResourceDto;
import com.smartreservation.common.dto.ResourceSearchCriteria;
import com.smartreservation.common.dto.ResourceUpsertCommand;
import com.smartreservation.common.enums.ResourceStatus;
import com.smartreservation.common.exception.SrmsException;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface ResourceRemoteService extends Remote {

    List<ResourceDto> search(ResourceSearchCriteria criteria) throws RemoteException;

    ResourceDto getById(long resourceId) throws RemoteException, SrmsException;

    ResourceDto create(ResourceUpsertCommand command) throws RemoteException, SrmsException;

    ResourceDto update(long resourceId, ResourceUpsertCommand command) throws RemoteException, SrmsException;

    ResourceDto setStatus(long resourceId, ResourceStatus status) throws RemoteException, SrmsException;
}