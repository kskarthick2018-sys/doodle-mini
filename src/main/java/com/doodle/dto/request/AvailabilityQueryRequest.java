package com.doodle.dto.request;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record AvailabilityQueryRequest(
        @NotNull LocalDateTime from,
        @NotNull LocalDateTime to
) {}
