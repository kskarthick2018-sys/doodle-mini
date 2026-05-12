package com.doodle.config;

import com.doodle.dto.request.CreateTimeSlotRequest;
import com.doodle.dto.request.CreateUserRequest;
import com.doodle.dto.request.ScheduleMeetingRequest;
import com.doodle.dto.response.TimeSlotResponse;
import com.doodle.dto.response.UserResponse;
import com.doodle.service.MeetingService;
import com.doodle.service.TimeSlotService;
import com.doodle.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;
import java.util.List;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class DataSeeder {

    @Bean
    CommandLineRunner seedData(UserService userService, TimeSlotService timeSlotService, MeetingService meetingService) {
        return args -> {
            log.info("Seeding demo data...");

            UserResponse alice = userService.createUser(new CreateUserRequest("alice@example.com", "Alice Smith"));
            UserResponse bob = userService.createUser(new CreateUserRequest("bob@example.com", "Bob Jones"));
            UserResponse carol = userService.createUser(new CreateUserRequest("carol@example.com", "Carol White"));

            LocalDateTime base = LocalDateTime.now().plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0);

            TimeSlotResponse slot1 = timeSlotService.createSlot(alice.calendarId(),
                    new CreateTimeSlotRequest(base, base.plusHours(1)));
            timeSlotService.createSlot(alice.calendarId(),
                    new CreateTimeSlotRequest(base.plusHours(2), base.plusHours(3)));
            timeSlotService.createSlot(bob.calendarId(),
                    new CreateTimeSlotRequest(base, base.plusMinutes(30)));

            meetingService.scheduleMeeting(new ScheduleMeetingRequest(
                    slot1.id(), alice.id(), "Team Sync", "Weekly team sync meeting",
                    List.of(bob.id(), carol.id())
            ));

            log.info("Demo data seeded. Users: alice={}, bob={}, carol={}", alice.id(), bob.id(), carol.id());
            log.info("Alice's calendarId={}, Bob's calendarId={}", alice.calendarId(), bob.calendarId());
        };
    }
}
