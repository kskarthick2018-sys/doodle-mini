package com.doodle.service;

import com.doodle.domain.model.Calendar;
import com.doodle.domain.model.User;
import com.doodle.dto.request.CreateUserRequest;
import com.doodle.dto.response.UserResponse;
import com.doodle.exception.ResourceNotFoundException;
import com.doodle.repository.CalendarRepository;
import com.doodle.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final CalendarRepository calendarRepository;

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("Email already registered: " + request.email());
        }

        User user = User.builder()
                .email(request.email())
                .name(request.name())
                .build();
        user = userRepository.save(user);

        // Each user automatically gets their own calendar
        Calendar calendar = Calendar.builder()
                .name(request.name() + "'s Calendar")
                .owner(user)
                .build();
        calendar = calendarRepository.save(calendar);
        user.setCalendar(calendar);

        log.info("Created user id={} with calendar id={}", user.getId(), calendar.getId());
        return toResponse(user, calendar.getId());
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        Long calendarId = calendarRepository.findByOwnerId(userId)
                .map(Calendar::getId)
                .orElse(null);
        return toResponse(user, calendarId);
    }

    public User getUserEntity(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
    }

    private UserResponse toResponse(User user, Long calendarId) {
        return new UserResponse(user.getId(), user.getEmail(), user.getName(), calendarId, user.getCreatedAt());
    }
}
