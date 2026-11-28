package com.klef.sdp.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CustomerHoldRequest(
        @NotNull @Positive Integer eventId,
        @NotNull @Positive @Max(10) Integer seatCount) {
}
