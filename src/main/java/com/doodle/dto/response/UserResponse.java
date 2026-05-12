package com.doodle.dto.response;

import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String email,
        String name,
        Long calendarId,
        LocalDateTime createdAt
) {}
