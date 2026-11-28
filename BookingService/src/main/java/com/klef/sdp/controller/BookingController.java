package com.klef.sdp.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.klef.sdp.dto.AvailabilityResponse;
import com.klef.sdp.dto.BookingResponse;
import com.klef.sdp.dto.CustomerHoldRequest;
import com.klef.sdp.dto.HoldRequest;
import com.klef.sdp.dto.UserResponse;
import com.klef.sdp.service.BookingService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/bookings")
public class BookingController {

    @Autowired
    private BookingService bookingService;

    @GetMapping("/")
    public String home() {
        return "Booking Service is Working.";
    }

    @GetMapping("/displayBooking/{bookingId}")
    public ResponseEntity<BookingResponse> getBookingById(@PathVariable int bookingId,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ownedBooking(bookingId, jwt));
    }
    @GetMapping("/availability/{eventId}")
    public ResponseEntity<AvailabilityResponse> checkAvailability(@Valid @PathVariable int eventId) {
        return ResponseEntity.ok(bookingService.checkAvailability(eventId));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<BookingResponse>> getBookingsByUser(@PathVariable int userId,
            @AuthenticationPrincipal Jwt jwt) {
        if (userId != currentUserId(jwt)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only view your own bookings.");
        }
        return ResponseEntity.ok(bookingService.getBookingsByUser(userId));
    }

    @GetMapping
    public ResponseEntity<List<BookingResponse>> getMyBookings(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(bookingService.getBookingsByUser(currentUserId(jwt)));
    }

    @PostMapping("/hold")
    public ResponseEntity<BookingResponse> holdSeats(@Valid @RequestBody CustomerHoldRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        HoldRequest hold = HoldRequest.builder().eventId(request.eventId())
                .seatCount(request.seatCount()).userId(currentUserId(jwt)).build();
        return ResponseEntity.ok(bookingService.holdSeats(hold));
    }

    @PostMapping("/confirm/{bookingId}")
    public ResponseEntity<BookingResponse> confirmBooking(@PathVariable int bookingId,
            @AuthenticationPrincipal Jwt jwt) {
        ownedBooking(bookingId, jwt);
        return ResponseEntity.ok(bookingService.confirmBooking(bookingId));
    }

    @PostMapping("/cancel/{bookingId}")
    public ResponseEntity<BookingResponse> cancelBooking(@PathVariable int bookingId,
            @AuthenticationPrincipal Jwt jwt) {
        ownedBooking(bookingId, jwt);
        return ResponseEntity.ok(bookingService.cancelBooking(bookingId));
    }
    @GetMapping("/displayUsersByEventId/{eventId}")
    public ResponseEntity<List<UserResponse>> displayUsersByEventId(@PathVariable int eventId){
    	
    	return ResponseEntity.ok(bookingService.displayUsersByEventId(eventId));
    }

    private int currentUserId(Jwt jwt) {
        return ((Number) jwt.getClaims().get("userId")).intValue();
    }

    private BookingResponse ownedBooking(int bookingId, Jwt jwt) {
        BookingResponse booking = bookingService.getBookingById(bookingId);
        if (booking.getUserId() != currentUserId(jwt)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This booking belongs to another account.");
        }
        return booking;
    }
}
