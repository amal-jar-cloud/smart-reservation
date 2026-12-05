package com.smartreservation.client;

import com.smartreservation.common.dto.ResourceDto;
import com.smartreservation.common.dto.ResourceSearchCriteria;
import com.smartreservation.common.dto.ResourceUpsertCommand;
import com.smartreservation.common.enums.ResourceStatus;
import com.smartreservation.common.exception.SrmsException;
import com.smartreservation.common.rmi.ResourceRemoteService;
import com.smartreservation.common.rmi.RmiNames;
import java.util.List;

/** Facade over the remote resource service. */
public final class ResourceClient {

    private final RemoteStub<ResourceRemoteService> stub;

    public ResourceClient(RmiServiceLocator locator) {
        this.stub = new RemoteStub<>(locator, RmiNames.RESOURCE_SERVICE, ResourceRemoteService.class);
    }

    public List<ResourceDto> search(ResourceSearchCriteria criteria) throws SrmsException {
        return stub.call(s -> s.search(criteria));
    }

    public ResourceDto getById(long resourceId) throws SrmsException {
        return stub.call(s -> s.getById(resourceId));
    }

    public ResourceDto create(ResourceUpsertCommand command) throws SrmsException {
        return stub.call(s -> s.create(command));
    }

    public ResourceDto update(long resourceId, ResourceUpsertCommand command) throws SrmsException {
        return stub.call(s -> s.update(resourceId, command));
    }

    public ResourceDto setStatus(long resourceId, ResourceStatus status) throws SrmsException {
        return stub.call(s -> s.setStatus(resourceId, status));
    }
}