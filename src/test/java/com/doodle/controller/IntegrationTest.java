package com.doodle.controller;

import com.doodle.dto.request.CreateTimeSlotRequest;
import com.doodle.dto.request.CreateUserRequest;
import com.doodle.dto.request.ScheduleMeetingRequest;
import com.doodle.dto.response.TimeSlotResponse;
import com.doodle.dto.response.UserResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class IntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;

    @Test
    @DisplayName("Full happy path: create user → add slot → schedule meeting → cancel")
    void fullHappyPath() throws Exception {
        // 1. Create user
        String userJson = objectMapper.writeValueAsString(
                new CreateUserRequest("test@example.com", "Test User"));
        MvcResult userResult = mvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON).content(userJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("test@example.com"))
                .andExpect(jsonPath("$.calendarId").isNotEmpty())
                .andReturn();

        UserResponse user = objectMapper.readValue(userResult.getResponse().getContentAsString(), UserResponse.class);
        Long calendarId = user.calendarId();

        // 2. Create time slot
        LocalDateTime start = LocalDateTime.now().plusDays(2).withHour(10).withMinute(0).withSecond(0).withNano(0);
        String slotJson = objectMapper.writeValueAsString(
                new CreateTimeSlotRequest(start, start.plusHours(1)));
        MvcResult slotResult = mvc.perform(post("/api/v1/calendars/{id}/slots", calendarId)
                        .contentType(MediaType.APPLICATION_JSON).content(slotJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("FREE"))
                .andExpect(jsonPath("$.durationMinutes").value(60))
                .andReturn();

        TimeSlotResponse slot = objectMapper.readValue(slotResult.getResponse().getContentAsString(), TimeSlotResponse.class);

        // 3. Schedule meeting
        String meetingJson = objectMapper.writeValueAsString(
                new ScheduleMeetingRequest(slot.id(), user.id(), "Planning Meeting", "Q3 planning", List.of()));
        MvcResult meetingResult = mvc.perform(post("/api/v1/meetings")
                        .contentType(MediaType.APPLICATION_JSON).content(meetingJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Planning Meeting"))
                .andExpect(jsonPath("$.organizer.email").value("test@example.com"))
                .andReturn();

        String meetingId = objectMapper.readTree(meetingResult.getResponse().getContentAsString())
                .get("id").asText();

        // 4. Slot should now be BOOKED
        mvc.perform(get("/api/v1/calendars/{cid}/slots/{sid}", calendarId, slot.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BOOKED"));

        // 5. Cancel meeting → slot goes back to FREE
        mvc.perform(delete("/api/v1/meetings/{id}", meetingId))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/calendars/{cid}/slots/{sid}", calendarId, slot.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FREE"));
    }

    @Test
    @DisplayName("Should reject duplicate email")
    void createUser_duplicateEmail() throws Exception {
        String userJson = objectMapper.writeValueAsString(
                new CreateUserRequest("dup@example.com", "User One"));
        mvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON).content(userJson))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON).content(userJson))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should return 409 on slot time conflict")
    void createSlot_conflict() throws Exception {
        String userJson = objectMapper.writeValueAsString(
                new CreateUserRequest("conflict@example.com", "Conflict User"));
        MvcResult userResult = mvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON).content(userJson))
                .andExpect(status().isCreated()).andReturn();
        Long calendarId = objectMapper.readValue(
                userResult.getResponse().getContentAsString(), UserResponse.class).calendarId();

        LocalDateTime start = LocalDateTime.now().plusDays(3).withHour(14).withMinute(0).withSecond(0).withNano(0);
        String slotJson = objectMapper.writeValueAsString(
                new CreateTimeSlotRequest(start, start.plusHours(2)));

        mvc.perform(post("/api/v1/calendars/{id}/slots", calendarId)
                .contentType(MediaType.APPLICATION_JSON).content(slotJson)).andExpect(status().isCreated());

        // Same overlapping time → 409
        mvc.perform(post("/api/v1/calendars/{id}/slots", calendarId)
                        .contentType(MediaType.APPLICATION_JSON).content(slotJson))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Availability endpoint returns aggregated free/busy summary")
    void availability_aggregated() throws Exception {
        String userJson = objectMapper.writeValueAsString(
                new CreateUserRequest("avail@example.com", "Avail User"));
        MvcResult userResult = mvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON).content(userJson))
                .andExpect(status().isCreated()).andReturn();
        Long calendarId = objectMapper.readValue(
                userResult.getResponse().getContentAsString(), UserResponse.class).calendarId();

        LocalDateTime base = LocalDateTime.now().plusDays(5).withHour(9).withMinute(0).withSecond(0).withNano(0);
        for (int i = 0; i < 3; i++) {
            LocalDateTime s = base.plusHours(i * 2L);
            mvc.perform(post("/api/v1/calendars/{id}/slots", calendarId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(
                            new CreateTimeSlotRequest(s, s.plusHours(1)))))
                    .andExpect(status().isCreated());
        }

        mvc.perform(get("/api/v1/calendars/{id}/slots/availability", calendarId)
                        .param("from", base.toString())
                        .param("to", base.plusHours(10).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSlots").value(3))
                .andExpect(jsonPath("$.freeSlots").value(3));
    }
}
