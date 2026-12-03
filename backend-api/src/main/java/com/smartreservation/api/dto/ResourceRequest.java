package com.smartreservation.api.dto;

import com.smartreservation.common.dto.ResourceUpsertCommand;
import com.smartreservation.common.enums.ResourceStatus;
import com.smartreservation.common.enums.ResourceType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ResourceRequest(
        @NotBlank String name,
        @NotNull ResourceType type,
        String description,
        String location,
        @Min(1) int capacity,
        ResourceStatus status) {

    public ResourceUpsertCommand toCommand() {
        return new ResourceUpsertCommand(name, type, description, location, capacity, status);
    }
}