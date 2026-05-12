package com.doodle.controller;

import com.doodle.dto.request.ScheduleMeetingRequest;
import com.doodle.dto.response.MeetingResponse;
import com.doodle.dto.response.PageResponse;
import com.doodle.service.MeetingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/meetings")
@RequiredArgsConstructor
@Tag(name = "Meetings", description = "Schedule and manage meetings")
public class MeetingController {

    private final MeetingService meetingService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Schedule a meeting on a FREE time slot")
    public MeetingResponse scheduleMeeting(@Valid @RequestBody ScheduleMeetingRequest request) {
        return meetingService.scheduleMeeting(request);
    }

    @GetMapping("/{meetingId}")
    @Operation(summary = "Get meeting details including participants")
    public MeetingResponse getMeeting(@PathVariable Long meetingId) {
        return meetingService.getMeeting(meetingId);
    }

    @GetMapping("/organizer/{organizerId}")
    @Operation(summary = "List meetings organized by a specific user")
    public PageResponse<MeetingResponse> getMeetingsByOrganizer(
            @PathVariable Long organizerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return meetingService.getMeetingsByOrganizer(organizerId, pageable);
    }

    @DeleteMapping("/{meetingId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cancel a meeting (releases the slot back to FREE)")
    public void cancelMeeting(@PathVariable Long meetingId) {
        meetingService.cancelMeeting(meetingId);
    }
}
