package com.smartreservation.common.dto;

import java.io.Serializable;
import java.time.Instant;

public record TimeSlotDto(Instant start, Instant end) implements Serializable {
}