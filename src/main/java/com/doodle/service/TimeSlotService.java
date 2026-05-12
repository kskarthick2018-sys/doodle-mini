package com.doodle.service;

import com.doodle.domain.enums.SlotStatus;
import com.doodle.domain.model.Calendar;
import com.doodle.domain.model.TimeSlot;
import com.doodle.dto.request.CreateTimeSlotRequest;
import com.doodle.dto.request.UpdateTimeSlotRequest;
import com.doodle.dto.response.AvailabilityResponse;
import com.doodle.dto.response.PageResponse;
import com.doodle.dto.response.TimeSlotResponse;
import com.doodle.exception.InvalidOperationException;
import com.doodle.exception.ResourceNotFoundException;
import com.doodle.exception.SlotConflictException;
import com.doodle.repository.CalendarRepository;
import com.doodle.repository.TimeSlotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class TimeSlotService {

    private final TimeSlotRepository timeSlotRepository;
    private final CalendarRepository calendarRepository;

    @Transactional
    public TimeSlotResponse createSlot(Long calendarId, CreateTimeSlotRequest request) {
        validateTimeRange(request.startTime(), request.endTime());

        Calendar calendar = calendarRepository.findById(calendarId)
                .orElseThrow(() -> new ResourceNotFoundException("Calendar", calendarId));

        if (timeSlotRepository.existsOverlappingSlotForNew(calendarId, request.startTime(), request.endTime())) {
            throw new SlotConflictException("A time slot already exists overlapping with the requested time range");
        }

        TimeSlot slot = TimeSlot.builder()
                .calendar(calendar)
                .startTime(request.startTime())
                .endTime(request.endTime())
                .status(SlotStatus.FREE)
                .build();
        slot = timeSlotRepository.save(slot);
        log.info("Created time slot id={} for calendar id={}", slot.getId(), calendarId);
        return toResponse(slot);
    }

    @Transactional(readOnly = true)
    public TimeSlotResponse getSlot(Long calendarId, Long slotId) {
        TimeSlot slot = timeSlotRepository.findByIdAndCalendarOwnerId(slotId, calendarId)
                .orElseGet(() -> timeSlotRepository.findById(slotId)
                        .filter(s -> s.getCalendar().getId().equals(calendarId))
                        .orElseThrow(() -> new ResourceNotFoundException("TimeSlot", slotId)));
        return toResponse(slot);
    }

    @Transactional(readOnly = true)
    public PageResponse<TimeSlotResponse> listSlots(Long calendarId, SlotStatus status, Pageable pageable) {
        Page<TimeSlot> page = (status != null)
                ? timeSlotRepository.findByCalendarIdAndStatus(calendarId, status, pageable)
                : timeSlotRepository.findByCalendarId(calendarId, pageable);
        return PageResponse.from(page.map(this::toResponse));
    }

    @Transactional
    public TimeSlotResponse updateSlot(Long calendarId, Long slotId, UpdateTimeSlotRequest request) {
        TimeSlot slot = timeSlotRepository.findById(slotId)
                .filter(s -> s.getCalendar().getId().equals(calendarId))
                .orElseThrow(() -> new ResourceNotFoundException("TimeSlot", slotId));

        if (slot.getStatus() == SlotStatus.BOOKED) {
            throw new InvalidOperationException("Cannot modify a booked time slot. Cancel the meeting first.");
        }

        LocalDateTime newStart = request.startTime() != null ? request.startTime() : slot.getStartTime();
        LocalDateTime newEnd = request.endTime() != null ? request.endTime() : slot.getEndTime();

        if (request.startTime() != null || request.endTime() != null) {
            validateTimeRange(newStart, newEnd);
            if (timeSlotRepository.existsOverlappingSlot(calendarId, slotId, newStart, newEnd)) {
                throw new SlotConflictException("Updated time range overlaps with another existing slot");
            }
            slot.setStartTime(newStart);
            slot.setEndTime(newEnd);
        }

        if (request.status() != null) {
            if (request.status() == SlotStatus.BOOKED) {
                throw new InvalidOperationException("Cannot manually set status to BOOKED. Schedule a meeting instead.");
            }
            slot.setStatus(request.status());
        }

        slot = timeSlotRepository.save(slot);
        log.info("Updated time slot id={}", slotId);
        return toResponse(slot);
    }

    @Transactional
    public void deleteSlot(Long calendarId, Long slotId) {
        TimeSlot slot = timeSlotRepository.findById(slotId)
                .filter(s -> s.getCalendar().getId().equals(calendarId))
                .orElseThrow(() -> new ResourceNotFoundException("TimeSlot", slotId));

        if (slot.getStatus() == SlotStatus.BOOKED) {
            throw new InvalidOperationException("Cannot delete a booked time slot. Cancel the meeting first.");
        }

        timeSlotRepository.delete(slot);
        log.info("Deleted time slot id={}", slotId);
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse getAvailability(Long calendarId, LocalDateTime from, LocalDateTime to) {
        if (!calendarRepository.existsById(calendarId)) {
            throw new ResourceNotFoundException("Calendar", calendarId);
        }
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("'from' must be before 'to'");
        }

        List<TimeSlot> slots = timeSlotRepository.findByCalendarIdAndTimeRange(calendarId, from, to);
        List<TimeSlotResponse> responses = slots.stream().map(this::toResponse).toList();

        long free = slots.stream().filter(s -> s.getStatus() == SlotStatus.FREE).count();
        long busy = slots.stream().filter(s -> s.getStatus() == SlotStatus.BUSY).count();
        long booked = slots.stream().filter(s -> s.getStatus() == SlotStatus.BOOKED).count();

        return new AvailabilityResponse(
                calendarId, from, to,
                slots.size(), (int) free, (int) busy, (int) booked,
                responses
        );
    }

    private void validateTimeRange(LocalDateTime start, LocalDateTime end) {
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("End time must be after start time");
        }
        long minutes = java.time.Duration.between(start, end).toMinutes();
        if (minutes < 15) {
            throw new IllegalArgumentException("Minimum slot duration is 15 minutes");
        }
    }

    TimeSlotResponse toResponse(TimeSlot slot) {
        Long meetingId = slot.getMeeting() != null ? slot.getMeeting().getId() : null;
        return new TimeSlotResponse(
                slot.getId(),
                slot.getCalendar().getId(),
                slot.getStartTime(),
                slot.getEndTime(),
                slot.getDurationMinutes(),
                slot.getStatus(),
                meetingId,
                slot.getCreatedAt(),
                slot.getUpdatedAt()
        );
    }
}
