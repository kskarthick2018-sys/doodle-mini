package com.doodle.service;

import com.doodle.domain.enums.SlotStatus;
import com.doodle.domain.model.Calendar;
import com.doodle.domain.model.TimeSlot;
import com.doodle.dto.request.CreateTimeSlotRequest;
import com.doodle.dto.request.UpdateTimeSlotRequest;
import com.doodle.dto.response.TimeSlotResponse;
import com.doodle.exception.InvalidOperationException;
import com.doodle.exception.ResourceNotFoundException;
import com.doodle.exception.SlotConflictException;
import com.doodle.repository.CalendarRepository;
import com.doodle.repository.TimeSlotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TimeSlotServiceTest {

    @Mock private TimeSlotRepository timeSlotRepository;
    @Mock private CalendarRepository calendarRepository;
    @InjectMocks private TimeSlotService timeSlotService;

    private Calendar calendar;
    private final LocalDateTime future = LocalDateTime.now().plusDays(1);

    @BeforeEach
    void setUp() {
        calendar = Calendar.builder().id(1L).name("Test Calendar").build();
    }

    @Nested
    @DisplayName("createSlot")
    class CreateSlot {

        @Test
        @DisplayName("should create slot successfully")
        void createSlot_success() {
            var request = new CreateTimeSlotRequest(future, future.plusHours(1));
            TimeSlot saved = TimeSlot.builder()
                    .id(10L).calendar(calendar)
                    .startTime(future).endTime(future.plusHours(1))
                    .status(SlotStatus.FREE).build();
            saved.setCreatedAt(LocalDateTime.now());
            saved.setUpdatedAt(LocalDateTime.now());

            when(calendarRepository.findById(1L)).thenReturn(Optional.of(calendar));
            when(timeSlotRepository.existsOverlappingSlotForNew(1L, future, future.plusHours(1))).thenReturn(false);
            when(timeSlotRepository.save(any())).thenReturn(saved);

            TimeSlotResponse response = timeSlotService.createSlot(1L, request);

            assertThat(response.id()).isEqualTo(10L);
            assertThat(response.status()).isEqualTo(SlotStatus.FREE);
            assertThat(response.durationMinutes()).isEqualTo(60);
        }

        @Test
        @DisplayName("should throw when calendar not found")
        void createSlot_calendarNotFound() {
            when(calendarRepository.findById(99L)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> timeSlotService.createSlot(99L, new CreateTimeSlotRequest(future, future.plusHours(1))))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("should throw when slot overlaps")
        void createSlot_conflict() {
            when(calendarRepository.findById(1L)).thenReturn(Optional.of(calendar));
            when(timeSlotRepository.existsOverlappingSlotForNew(any(), any(), any())).thenReturn(true);
            assertThatThrownBy(() -> timeSlotService.createSlot(1L, new CreateTimeSlotRequest(future, future.plusHours(1))))
                    .isInstanceOf(SlotConflictException.class);
        }

        @Test
        @DisplayName("should throw when duration under 15 minutes")
        void createSlot_tooShort() {
            var request = new CreateTimeSlotRequest(future, future.plusMinutes(10));
            when(calendarRepository.findById(1L)).thenReturn(Optional.of(calendar));
            assertThatThrownBy(() -> timeSlotService.createSlot(1L, request))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("15 minutes");
        }

        @Test
        @DisplayName("should throw when end before start")
        void createSlot_endBeforeStart() {
            var request = new CreateTimeSlotRequest(future, future.minusHours(1));
            when(calendarRepository.findById(1L)).thenReturn(Optional.of(calendar));
            assertThatThrownBy(() -> timeSlotService.createSlot(1L, request))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("updateSlot")
    class UpdateSlot {

        @Test
        @DisplayName("should update status to BUSY")
        void updateSlot_statusBusy() {
            TimeSlot slot = buildSlot(SlotStatus.FREE);
            when(timeSlotRepository.findById(10L)).thenReturn(Optional.of(slot));
            when(timeSlotRepository.save(any())).thenReturn(slot);

            var request = new UpdateTimeSlotRequest(null, null, SlotStatus.BUSY);
            TimeSlotResponse response = timeSlotService.updateSlot(1L, 10L, request);
            assertThat(response.status()).isEqualTo(SlotStatus.BUSY);
        }

        @Test
        @DisplayName("should throw when modifying BOOKED slot")
        void updateSlot_bookedSlot() {
            TimeSlot slot = buildSlot(SlotStatus.BOOKED);
            when(timeSlotRepository.findById(10L)).thenReturn(Optional.of(slot));

            assertThatThrownBy(() -> timeSlotService.updateSlot(1L, 10L,
                    new UpdateTimeSlotRequest(null, null, SlotStatus.FREE)))
                    .isInstanceOf(InvalidOperationException.class);
        }

        @Test
        @DisplayName("should reject setting status to BOOKED manually")
        void updateSlot_setBookedManually() {
            TimeSlot slot = buildSlot(SlotStatus.FREE);
            when(timeSlotRepository.findById(10L)).thenReturn(Optional.of(slot));

            assertThatThrownBy(() -> timeSlotService.updateSlot(1L, 10L,
                    new UpdateTimeSlotRequest(null, null, SlotStatus.BOOKED)))
                    .isInstanceOf(InvalidOperationException.class);
        }
    }

    @Nested
    @DisplayName("deleteSlot")
    class DeleteSlot {

        @Test
        @DisplayName("should delete FREE slot")
        void deleteSlot_free() {
            TimeSlot slot = buildSlot(SlotStatus.FREE);
            when(timeSlotRepository.findById(10L)).thenReturn(Optional.of(slot));

            timeSlotService.deleteSlot(1L, 10L);
            verify(timeSlotRepository).delete(slot);
        }

        @Test
        @DisplayName("should throw when deleting BOOKED slot")
        void deleteSlot_booked() {
            TimeSlot slot = buildSlot(SlotStatus.BOOKED);
            when(timeSlotRepository.findById(10L)).thenReturn(Optional.of(slot));

            assertThatThrownBy(() -> timeSlotService.deleteSlot(1L, 10L))
                    .isInstanceOf(InvalidOperationException.class);
        }
    }

    private TimeSlot buildSlot(SlotStatus status) {
        TimeSlot slot = TimeSlot.builder()
                .id(10L).calendar(calendar)
                .startTime(future).endTime(future.plusHours(1))
                .status(status).build();
        slot.setCreatedAt(LocalDateTime.now());
        slot.setUpdatedAt(LocalDateTime.now());
        return slot;
    }
}
