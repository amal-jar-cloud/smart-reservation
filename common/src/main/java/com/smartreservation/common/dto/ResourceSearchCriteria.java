package com.smartreservation.common.dto;

import com.smartreservation.common.enums.ResourceStatus;
import com.smartreservation.common.enums.ResourceType;
import java.io.Serializable;

/** Every field is optional: null means "do not filter on this". */
public record ResourceSearchCriteria(
        ResourceType type,
        Integer minCapacity,
        String location,
        String text,
        ResourceStatus status) implements Serializable {

    public static ResourceSearchCriteria none() {
        return new ResourceSearchCriteria(null, null, null, null, null);
    }
}