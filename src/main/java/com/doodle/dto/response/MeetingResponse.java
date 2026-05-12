package com.doodle.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record MeetingResponse(
        Long id,
        String title,
        String description,
        Long timeSlotId,
        LocalDateTime startTime,
        LocalDateTime endTime,
        long durationMinutes,
        UserSummary organizer,
        List<UserSummary> participants,
        LocalDateTime createdAt
) {
    public record UserSummary(Long id, String name, String email) {}
}
