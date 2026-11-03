package com.klef.sdp.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.klef.sdp.dto.AvailabilityResponse;
import com.klef.sdp.dto.BookingResponse;
import com.klef.sdp.dto.HoldRequest;

@FeignClient(name = "BookingService", url = "${booking.service.url}")
public interface BookingClient {

    @GetMapping("/bookings/displayBooking/{bookingId}")
    BookingResponse getBookingById(
            @PathVariable("bookingId") int bookingId,
            @RequestHeader("Authorization") String authorization
    );

    @GetMapping("/bookings/availability/{eventId}")
    AvailabilityResponse checkAvailability(
            @PathVariable("eventId") int eventId,
            @RequestHeader("Authorization") String authorization
    );

    @PostMapping("/bookings/hold")
    BookingResponse holdSeats(
            @RequestBody HoldRequest request,
            @RequestHeader("Authorization") String authorization
    );

    @PostMapping("/bookings/confirm/{bookingId}")
    BookingResponse confirmBooking(
            @PathVariable("bookingId") int bookingId,
            @RequestHeader("Authorization") String authorization
    );

    @PostMapping("/bookings/cancel/{bookingId}")
    BookingResponse cancelBooking(
            @PathVariable("bookingId") int bookingId,
            @RequestHeader("Authorization") String authorization
    );
    @GetMapping("/bookings/user/{userId}")
    List<BookingResponse> getMyBookings(
            @PathVariable("userId") int userId,
            @RequestHeader("Authorization") String authorization
    );
}
