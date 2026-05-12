package com.doodle.dto.request;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record CreateTimeSlotRequest(
        @NotNull @Future LocalDateTime startTime,
        @NotNull LocalDateTime endTime
) {}
