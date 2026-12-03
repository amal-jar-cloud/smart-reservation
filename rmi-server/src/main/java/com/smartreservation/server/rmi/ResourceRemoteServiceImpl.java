package com.smartreservation.server.rmi;

import com.smartreservation.common.dto.ResourceDto;
import com.smartreservation.common.dto.ResourceSearchCriteria;
import com.smartreservation.common.dto.ResourceUpsertCommand;
import com.smartreservation.common.enums.ResourceStatus;
import com.smartreservation.common.exception.SrmsException;
import com.smartreservation.common.rmi.ResourceRemoteService;
import com.smartreservation.server.service.ResourceService;
import java.rmi.RemoteException;
import java.util.List;

/** Thin RMI adapter. Stateless, so it is safe for concurrent RMI calls. */
public class ResourceRemoteServiceImpl implements ResourceRemoteService {

    private final ResourceService resources = new ResourceService();

    @Override
    public List<ResourceDto> search(ResourceSearchCriteria criteria) throws RemoteException {
        try {
            return resources.search(criteria);
        } catch (SrmsException e) {
            throw new RemoteException(e.getMessage(), e);
        }
    }

    @Override
    public ResourceDto getById(long resourceId) throws SrmsException {
        return resources.getById(resourceId);
    }

    @Override
    public ResourceDto create(ResourceUpsertCommand command) throws SrmsException {
        return resources.create(command);
    }

    @Override
    public ResourceDto update(long resourceId, ResourceUpsertCommand command) throws SrmsException {
        return resources.update(resourceId, command);
    }

    @Override
    public ResourceDto setStatus(long resourceId, ResourceStatus status) throws SrmsException {
        return resources.setStatus(resourceId, status);
    }
}