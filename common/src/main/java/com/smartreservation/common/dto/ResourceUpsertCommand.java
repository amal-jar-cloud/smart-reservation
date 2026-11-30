package com.smartreservation.common.dto;

import com.smartreservation.common.enums.ResourceStatus;
import com.smartreservation.common.enums.ResourceType;
import java.io.Serializable;

public record ResourceUpsertCommand(
        String name,
        ResourceType type,
        String description,
        String location,
        int capacity,
        ResourceStatus status) implements Serializable {
}