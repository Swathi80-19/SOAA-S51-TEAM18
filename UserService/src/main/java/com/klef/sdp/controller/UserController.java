package com.klef.sdp.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.klef.sdp.client.EventClient;
import com.klef.sdp.client.BookingClient;
import com.klef.sdp.dto.BookingResponse;
import com.klef.sdp.dto.CustomerHoldRequest;
import com.klef.sdp.dto.HoldRequest;
import com.klef.sdp.dto.LoginRequest;
import com.klef.sdp.dto.LoginResponse;
import com.klef.sdp.dto.RegisterRequest;
import com.klef.sdp.entity.User;
import com.klef.sdp.service.UserService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;
    private final BookingClient bookingClient;

    public UserController(
            UserService userService,
            EventClient eventClient,
            BookingClient bookingClient) {

        this.userService = userService;
        this.bookingClient = bookingClient;
    }

    @PostMapping("/register")
    public ResponseEntity<User> register(
            @Valid @RequestBody RegisterRequest request) {

        return ResponseEntity.ok(
                userService.register(request)
        );
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request) {

        return ResponseEntity.ok(
                userService.login(request)
        );
    }

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize(
            "hasAnyRole('USER','ORGANIZER','ADMIN')"
    )
    @GetMapping("/profile")
    public ResponseEntity<User> profile(
            Authentication authentication) {

        String email =
                authentication.getName();

        return ResponseEntity.ok(
                userService.getUserByEmail(email)
        );
    }

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/displayAllUsers")
    public ResponseEntity<List<User>> getAllUsers() {

        return ResponseEntity.ok(
                userService.getAllUsers()
        );
    }

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/displayUserById/{id}")
    public ResponseEntity<User> getUserById(
            @PathVariable Integer id) {

        return ResponseEntity.ok(
                userService.getUserById(id)
        );
    }

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize(
            "hasAnyRole('USER','ORGANIZER','ADMIN')"
    )
    @PutMapping("/update/{id}")
    public ResponseEntity<User> updateUserById(
            @PathVariable Integer id,
            @Valid @RequestBody User user,
            Authentication authentication) {

        return ResponseEntity.ok(
                userService.updateUserById(
                        id,
                        user,
                        authentication
                )
        );
    }

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize(
            "hasAnyRole('USER','ORGANIZER','ADMIN')"
    )
    @DeleteMapping("/delete/{id}")
    public ResponseEntity<String> deleteUserById(
            @PathVariable Integer id,
            Authentication authentication) {

        return ResponseEntity.ok(
                userService.deleteUserById(
                        id,
                        authentication
                )
        );
    }
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/bookings")
    public ResponseEntity<List<BookingResponse>> myBookings(
            Authentication authentication, @RequestHeader("Authorization") String authorization) {
        return ResponseEntity.ok(bookingClient.getMyBookings(currentUserId(authentication), authorization));
    }

    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/bookings/{bookingId}")
    public ResponseEntity<BookingResponse> booking(
            @PathVariable int bookingId, Authentication authentication,
            @RequestHeader("Authorization") String authorization) {
        return ResponseEntity.ok(ownedBooking(bookingId, authentication, authorization));
    }

    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/bookings/hold")
    public ResponseEntity<BookingResponse> hold(
            @Valid @RequestBody CustomerHoldRequest request, Authentication authentication,
            @RequestHeader("Authorization") String authorization) {
        HoldRequest hold = HoldRequest.builder().eventId(request.eventId())
            .seatCount(request.seatCount()).userId(currentUserId(authentication)).build();
        return ResponseEntity.ok(bookingClient.holdSeats(hold, authorization));
    }

    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/bookings/confirm/{bookingId}")
    public ResponseEntity<BookingResponse> confirm(
            @PathVariable int bookingId, Authentication authentication,
            @RequestHeader("Authorization") String authorization) {
        ownedBooking(bookingId, authentication, authorization);
        return ResponseEntity.ok(bookingClient.confirmBooking(bookingId, authorization));
    }

    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/bookings/cancel/{bookingId}")
    public ResponseEntity<BookingResponse> cancel(
            @PathVariable int bookingId, Authentication authentication,
            @RequestHeader("Authorization") String authorization) {
        ownedBooking(bookingId, authentication, authorization);
        return ResponseEntity.ok(bookingClient.cancelBooking(bookingId, authorization));
    }

    private int currentUserId(Authentication authentication) {
        return userService.getUserByEmail(authentication.getName()).getId();
    }

    private BookingResponse ownedBooking(int bookingId, Authentication authentication, String authorization) {
        BookingResponse booking = bookingClient.getBookingById(bookingId, authorization);
        if (booking.getUserId() != currentUserId(authentication)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This booking belongs to another account.");
        }
        return booking;
    }

}
