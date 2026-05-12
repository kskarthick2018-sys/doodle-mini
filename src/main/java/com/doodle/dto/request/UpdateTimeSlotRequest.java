package com.doodle.dto.request;

import com.doodle.domain.enums.SlotStatus;
import jakarta.validation.constraints.Future;

import java.time.LocalDateTime;

public record UpdateTimeSlotRequest(
        @Future LocalDateTime startTime,
        LocalDateTime endTime,
        SlotStatus status
) {}
