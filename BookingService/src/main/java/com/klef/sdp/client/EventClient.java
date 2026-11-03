package com.klef.sdp.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;

import com.klef.sdp.dto.EventResponse;

@FeignClient(name = "EventService", url = "${event.service.url:http://localhost:8082}/events")
public interface EventClient {

    @GetMapping("/displayEventById/{eventId}")
    EventResponse checkAvailability(@PathVariable int eventId);

    @PutMapping("/inventory/hold/{eventId}/{seatCount}")
    Boolean holdSeats(@PathVariable int eventId, @PathVariable int seatCount);

    @PutMapping("/inventory/confirm/{eventId}/{seatCount}")
    Boolean confirmSeats(@PathVariable int eventId, @PathVariable int seatCount);

    @PutMapping("/inventory/release-held/{eventId}/{seatCount}")
    Boolean releaseHeldSeats(@PathVariable int eventId, @PathVariable int seatCount); 

    @PutMapping("/inventory/release-booked/{eventId}/{seatCount}")
    Boolean releaseBookedSeats(@PathVariable int eventId, @PathVariable int seatCount);
}
