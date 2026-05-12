package com.doodle.service;

import com.doodle.domain.enums.SlotStatus;
import com.doodle.domain.model.Meeting;
import com.doodle.domain.model.TimeSlot;
import com.doodle.domain.model.User;
import com.doodle.dto.request.ScheduleMeetingRequest;
import com.doodle.dto.response.MeetingResponse;
import com.doodle.dto.response.PageResponse;
import com.doodle.exception.InvalidOperationException;
import com.doodle.exception.ResourceNotFoundException;
import com.doodle.repository.MeetingRepository;
import com.doodle.repository.TimeSlotRepository;
import com.doodle.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class MeetingService {

    private final MeetingRepository meetingRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final UserRepository userRepository;

    @Transactional
    public MeetingResponse scheduleMeeting(ScheduleMeetingRequest request) {
        TimeSlot slot = timeSlotRepository.findById(request.timeSlotId())
                .orElseThrow(() -> new ResourceNotFoundException("TimeSlot", request.timeSlotId()));

        if (slot.getStatus() != SlotStatus.FREE) {
            throw new InvalidOperationException(
                    "Time slot is not available. Current status: " + slot.getStatus());
        }

        User organizer = userRepository.findById(request.organizerId())
                .orElseThrow(() -> new ResourceNotFoundException("User", request.organizerId()));

        List<User> participants = List.of();
        if (request.participantIds() != null && !request.participantIds().isEmpty()) {
            participants = userRepository.findAllById(request.participantIds());
        }

        Meeting meeting = Meeting.builder()
                .title(request.title())
                .description(request.description())
                .timeSlot(slot)
                .organizer(organizer)
                .participants(participants)
                .build();

        slot.setStatus(SlotStatus.BOOKED);
        timeSlotRepository.save(slot);

        meeting = meetingRepository.save(meeting);
        log.info("Scheduled meeting id={} on slot id={} by user id={}",
                meeting.getId(), slot.getId(), organizer.getId());
        return toResponse(meeting);
    }

    @Transactional(readOnly = true)
    public MeetingResponse getMeeting(Long meetingId) {
        Meeting meeting = meetingRepository.findByIdWithDetails(meetingId)
                .orElseThrow(() -> new ResourceNotFoundException("Meeting", meetingId));
        return toResponse(meeting);
    }

    @Transactional(readOnly = true)
    public PageResponse<MeetingResponse> getMeetingsByOrganizer(Long organizerId, Pageable pageable) {
        if (!userRepository.existsById(organizerId)) {
            throw new ResourceNotFoundException("User", organizerId);
        }
        Page<Meeting> page = meetingRepository.findByOrganizerId(organizerId, pageable);
        return PageResponse.from(page.map(this::toResponse));
    }

    @Transactional
    public void cancelMeeting(Long meetingId) {
        Meeting meeting = meetingRepository.findByIdWithDetails(meetingId)
                .orElseThrow(() -> new ResourceNotFoundException("Meeting", meetingId));

        TimeSlot slot = meeting.getTimeSlot();
        slot.setStatus(SlotStatus.FREE);
        timeSlotRepository.save(slot);

        meetingRepository.delete(meeting);
        log.info("Cancelled meeting id={}, slot id={} is now FREE", meetingId, slot.getId());
    }

    private MeetingResponse toResponse(Meeting meeting) {
        TimeSlot slot = meeting.getTimeSlot();
        MeetingResponse.UserSummary organizer = toSummary(meeting.getOrganizer());
        List<MeetingResponse.UserSummary> participants = meeting.getParticipants()
                .stream().map(this::toSummary).toList();

        return new MeetingResponse(
                meeting.getId(),
                meeting.getTitle(),
                meeting.getDescription(),
                slot.getId(),
                slot.getStartTime(),
                slot.getEndTime(),
                slot.getDurationMinutes(),
                organizer,
                participants,
                meeting.getCreatedAt()
        );
    }

    private MeetingResponse.UserSummary toSummary(User user) {
        return new MeetingResponse.UserSummary(user.getId(), user.getName(), user.getEmail());
    }
}
