package com.doodle.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record AvailabilityResponse(
        Long calendarId,
        LocalDateTime from,
        LocalDateTime to,
        int totalSlots,
        int freeSlots,
        int busySlots,
        int bookedSlots,
        List<TimeSlotResponse> slots
) {}
