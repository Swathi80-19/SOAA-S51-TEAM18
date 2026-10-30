package com.klef.sdp.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.klef.sdp.dto.UserResponse;

@FeignClient(
    name = "BookingService",
    url = "http://localhost:8083"
)
public interface BookingClient {

    @GetMapping("/bookings/displayUsersByEventId/{eventId}")
    List<UserResponse> displayUsersByEventId(
        @PathVariable("eventId") int eventId
    );
}