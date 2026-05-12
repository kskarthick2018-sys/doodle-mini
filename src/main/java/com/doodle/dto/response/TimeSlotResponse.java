package com.doodle.dto.response;

import com.doodle.domain.enums.SlotStatus;

import java.time.LocalDateTime;

public record TimeSlotResponse(
        Long id,
        Long calendarId,
        LocalDateTime startTime,
        LocalDateTime endTime,
        long durationMinutes,
        SlotStatus status,
        Long meetingId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
