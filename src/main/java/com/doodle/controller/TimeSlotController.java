package com.doodle.controller;

import com.doodle.domain.enums.SlotStatus;
import com.doodle.dto.request.CreateTimeSlotRequest;
import com.doodle.dto.request.UpdateTimeSlotRequest;
import com.doodle.dto.response.AvailabilityResponse;
import com.doodle.dto.response.PageResponse;
import com.doodle.dto.response.TimeSlotResponse;
import com.doodle.service.TimeSlotService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/v1/calendars/{calendarId}/slots")
@RequiredArgsConstructor
@Tag(name = "Time Slots", description = "Manage time slots within a calendar")
public class TimeSlotController {

    private final TimeSlotService timeSlotService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new time slot")
    public TimeSlotResponse createSlot(
            @PathVariable Long calendarId,
            @Valid @RequestBody CreateTimeSlotRequest request) {
        return timeSlotService.createSlot(calendarId, request);
    }

    @GetMapping("/{slotId}")
    @Operation(summary = "Get a specific time slot")
    public TimeSlotResponse getSlot(@PathVariable Long calendarId, @PathVariable Long slotId) {
        return timeSlotService.getSlot(calendarId, slotId);
    }

    @GetMapping
    @Operation(summary = "List all slots in a calendar, optionally filtered by status")
    public PageResponse<TimeSlotResponse> listSlots(
            @PathVariable Long calendarId,
            @RequestParam(required = false) SlotStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("startTime").ascending());
        return timeSlotService.listSlots(calendarId, status, pageable);
    }

    @PatchMapping("/{slotId}")
    @Operation(summary = "Update a time slot's time range or status (FREE/BUSY)")
    public TimeSlotResponse updateSlot(
            @PathVariable Long calendarId,
            @PathVariable Long slotId,
            @Valid @RequestBody UpdateTimeSlotRequest request) {
        return timeSlotService.updateSlot(calendarId, slotId, request);
    }

    @DeleteMapping("/{slotId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a time slot (only FREE or BUSY slots can be deleted)")
    public void deleteSlot(@PathVariable Long calendarId, @PathVariable Long slotId) {
        timeSlotService.deleteSlot(calendarId, slotId);
    }

    @GetMapping("/availability")
    @Operation(summary = "Query free/busy availability for a calendar within a time range")
    public AvailabilityResponse getAvailability(
            @PathVariable Long calendarId,
            @Parameter(description = "ISO datetime, e.g. 2025-06-01T09:00:00")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return timeSlotService.getAvailability(calendarId, from, to);
    }
}
