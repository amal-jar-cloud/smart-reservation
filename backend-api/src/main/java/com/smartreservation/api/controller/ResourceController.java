package com.smartreservation.api.controller;

import com.smartreservation.api.dto.ResourceRequest;
import com.smartreservation.api.security.AuthenticatedUser;
import com.smartreservation.client.ResourceClient;
import com.smartreservation.common.dto.ResourceDto;
import com.smartreservation.common.dto.ResourceSearchCriteria;
import com.smartreservation.common.enums.ResourceStatus;
import com.smartreservation.common.enums.ResourceType;
import com.smartreservation.common.exception.SrmsException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Browsing is public. Creating, editing and changing status require an administrator. */
@RestController
@RequestMapping("/api/resources")
public class ResourceController {

    private final ResourceClient resources;

    public ResourceController(ResourceClient resources) {
        this.resources = resources;
    }

    @GetMapping
    public List<ResourceDto> search(@RequestParam(required = false) ResourceType type,
                                    @RequestParam(required = false) Integer minCapacity,
                                    @RequestParam(required = false) String location,
                                    @RequestParam(required = false) String text,
                                    @RequestParam(required = false) ResourceStatus status) throws SrmsException {
        return resources.search(new ResourceSearchCriteria(type, minCapacity, location, text, status));
    }

    @GetMapping("/{id}")
    public ResourceDto get(@PathVariable long id) throws SrmsException {
        return resources.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResourceDto create(@Valid @RequestBody ResourceRequest request, HttpServletRequest http)
            throws SrmsException {
        AuthenticatedUser.from(http).requireAdmin();
        return resources.create(request.toCommand());
    }

    @PutMapping("/{id}")
    public ResourceDto update(@PathVariable long id,
                              @Valid @RequestBody ResourceRequest request,
                              HttpServletRequest http) throws SrmsException {
        AuthenticatedUser.from(http).requireAdmin();
        return resources.update(id, request.toCommand());
    }

    @PatchMapping("/{id}/status")
    public ResourceDto changeStatus(@PathVariable long id,
                                    @RequestParam ResourceStatus status,
                                    HttpServletRequest http) throws SrmsException {
        AuthenticatedUser.from(http).requireAdmin();
        return resources.setStatus(id, status);
    }
}