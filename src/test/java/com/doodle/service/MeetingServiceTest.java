package com.doodle.service;

import com.doodle.domain.enums.SlotStatus;
import com.doodle.domain.model.*;
import com.doodle.dto.request.ScheduleMeetingRequest;
import com.doodle.dto.response.MeetingResponse;
import com.doodle.exception.InvalidOperationException;
import com.doodle.exception.ResourceNotFoundException;
import com.doodle.repository.MeetingRepository;
import com.doodle.repository.TimeSlotRepository;
import com.doodle.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MeetingServiceTest {

    @Mock private MeetingRepository meetingRepository;
    @Mock private TimeSlotRepository timeSlotRepository;
    @Mock private UserRepository userRepository;
    @InjectMocks private MeetingService meetingService;

    private User organizer;
    private Calendar calendar;
    private TimeSlot freeSlot;
    private final LocalDateTime future = LocalDateTime.now().plusDays(1);

    @BeforeEach
    void setUp() {
        organizer = User.builder().id(1L).email("alice@test.com").name("Alice").build();
        organizer.setCreatedAt(LocalDateTime.now());
        calendar = Calendar.builder().id(1L).name("Alice's Calendar").owner(organizer).build();
        calendar.setCreatedAt(LocalDateTime.now());
        freeSlot = TimeSlot.builder()
                .id(5L).calendar(calendar)
                .startTime(future).endTime(future.plusHours(1))
                .status(SlotStatus.FREE).build();
        freeSlot.setCreatedAt(LocalDateTime.now());
        freeSlot.setUpdatedAt(LocalDateTime.now());
    }

    @Test
    @DisplayName("should schedule meeting on FREE slot and mark it BOOKED")
    void scheduleMeeting_success() {
        User bob = User.builder().id(2L).email("bob@test.com").name("Bob").build();
        Meeting saved = Meeting.builder()
                .id(100L).title("Sync").description("desc")
                .timeSlot(freeSlot).organizer(organizer).participants(List.of(bob)).build();
        saved.setCreatedAt(LocalDateTime.now());

        when(timeSlotRepository.findById(5L)).thenReturn(Optional.of(freeSlot));
        when(userRepository.findById(1L)).thenReturn(Optional.of(organizer));
        when(userRepository.findAllById(List.of(2L))).thenReturn(List.of(bob));
        when(meetingRepository.save(any())).thenReturn(saved);

        MeetingResponse response = meetingService.scheduleMeeting(
                new ScheduleMeetingRequest(5L, 1L, "Sync", "desc", List.of(2L)));

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.title()).isEqualTo("Sync");
        assertThat(freeSlot.getStatus()).isEqualTo(SlotStatus.BOOKED);
        verify(timeSlotRepository).save(freeSlot);
    }

    @Test
    @DisplayName("should throw when slot is not FREE")
    void scheduleMeeting_slotNotFree() {
        freeSlot.setStatus(SlotStatus.BUSY);
        when(timeSlotRepository.findById(5L)).thenReturn(Optional.of(freeSlot));

        assertThatThrownBy(() -> meetingService.scheduleMeeting(
                new ScheduleMeetingRequest(5L, 1L, "Sync", null, null)))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessageContaining("BUSY");
    }

    @Test
    @DisplayName("should throw when slot not found")
    void scheduleMeeting_slotNotFound() {
        when(timeSlotRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> meetingService.scheduleMeeting(
                new ScheduleMeetingRequest(99L, 1L, "Sync", null, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("should cancel meeting and release slot to FREE")
    void cancelMeeting_success() {
        freeSlot.setStatus(SlotStatus.BOOKED);
        Meeting meeting = Meeting.builder()
                .id(100L).title("Sync")
                .timeSlot(freeSlot).organizer(organizer).participants(new ArrayList<>()).build();
        meeting.setCreatedAt(LocalDateTime.now());

        when(meetingRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(meeting));

        meetingService.cancelMeeting(100L);

        assertThat(freeSlot.getStatus()).isEqualTo(SlotStatus.FREE);
        verify(meetingRepository).delete(meeting);
        verify(timeSlotRepository).save(freeSlot);
    }
}
