package com.klef.sdp.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.klef.sdp.dto.AvailabilityResponse;
import com.klef.sdp.dto.BookingResponse;
import com.klef.sdp.dto.HoldRequest;

@FeignClient(name = "BookingService")
public interface BookingClient {

    @GetMapping("/bookings/displayBooking/{bookingId}")
    BookingResponse getBookingById(
            @PathVariable("bookingId") int bookingId);

    @GetMapping("/bookings/availability/{eventId}")
    AvailabilityResponse checkAvailability(
            @PathVariable("eventId") int eventId);

    @PostMapping("/bookings/hold")
    BookingResponse holdSeats(
            @RequestBody HoldRequest request);

    @PostMapping("/bookings/confirm/{bookingId}")
    BookingResponse confirmBooking(
            @PathVariable("bookingId") int bookingId);

    @PostMapping("/bookings/cancel/{bookingId}")
    BookingResponse cancelBooking(
            @PathVariable("bookingId") int bookingId);
}