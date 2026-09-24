package com.klef.sdp.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.klef.sdp.dto.AvailabilityResponse;
import com.klef.sdp.dto.BookingResponse;
import com.klef.sdp.dto.HoldRequest;
import com.klef.sdp.dto.LoginRequest;
import com.klef.sdp.dto.LoginResponse;
import com.klef.sdp.dto.RegisterRequest;
import com.klef.sdp.dto.UserResponse;
import com.klef.sdp.entity.Event;
import com.klef.sdp.entity.User;
import com.klef.sdp.service.UserService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/users")
public class UserController {

    @Autowired
    private UserService userService;

    // =========================
    // HOME
    // =========================

    @GetMapping("/")
    public String home() {
        return "User Service is Working.";
    }

    // =========================
    // REGISTER
    // =========================

    @PostMapping("/register")
    public ResponseEntity<User> register(
            @Valid @RequestBody RegisterRequest request) {

        return ResponseEntity.ok(
                userService.register(request)
        );
    }

    // =========================
    // LOGIN
    // =========================

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request) {

        return ResponseEntity.ok(
                userService.login(request)
        );
    }

    // =========================
    // GET USER BY EMAIL
    // =========================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN', 'ORGANIZER')")
    @GetMapping("/displayUserByEmail/{email}")
    public ResponseEntity<User> getUserByEmail(
            @PathVariable String email) {

        return ResponseEntity.ok(
                userService.getUserByEmail(email)
        );
    }

    // =========================
    // GET USER BY ID
    // =========================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN', 'ORGANIZER')")
    @GetMapping("/displayUserById/{id}")
    public ResponseEntity<User> getUserById(
            @PathVariable Integer id) {

        return ResponseEntity.ok(
                userService.getUserById(id)
        );
    }

    // =========================
    // GET ALL USERS
    // =========================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/displayAllUsers")
    public ResponseEntity<List<User>> getAllUsers() {

        return ResponseEntity.ok(
                userService.getAllUsers()
        );
    }

    // =========================
    // UPDATE USER
    // =========================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN', 'ORGANIZER')")
    @PutMapping("/updateUserById/{id}")
    public ResponseEntity<User> updateUserById(
            @PathVariable Integer id,
            @RequestBody User updatedUser,
            Authentication authentication) {

        return ResponseEntity.ok(
                userService.updateUserById(
                        id,
                        updatedUser,
                        authentication
                )
        );
    }

    // =========================
    // DELETE USER
    // =========================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN', 'ORGANIZER')")
    @DeleteMapping("/deleteUserById/{id}")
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

    // =====================================================
    // BOOKING SERVICE
    // =====================================================

    // =========================
    // GET BOOKING
    // =========================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN', 'ORGANIZER')")
    @GetMapping("/displayBooking/{bookingId}")
    public ResponseEntity<BookingResponse> getBookingById(
            @PathVariable int bookingId,
            HttpServletRequest request) {

        String authorization =
                request.getHeader("Authorization");

        return ResponseEntity.ok(
                userService.getBookingById(
                        bookingId,
                        authorization
                )
        );
    }

    // =========================
    // CHECK AVAILABILITY
    // =========================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN', 'ORGANIZER')")
    @GetMapping("/availability/{eventId}")
    public ResponseEntity<AvailabilityResponse> checkAvailability(
            @PathVariable int eventId,
            HttpServletRequest request) {

        String authorization =
                request.getHeader("Authorization");

        return ResponseEntity.ok(
                userService.checkAvailability(
                        eventId,
                        authorization
                )
        );
    }

    // =========================
    // HOLD SEATS
    // =========================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/hold")
    public ResponseEntity<BookingResponse> holdSeats(
            @Valid @RequestBody HoldRequest request,
            HttpServletRequest httpRequest) {

        String authorization =
                httpRequest.getHeader("Authorization");

        return ResponseEntity.ok(
                userService.holdSeats(
                        request,
                        authorization
                )
        );
    }

    // =========================
    // CONFIRM BOOKING
    // =========================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/confirm/{bookingId}")
    public ResponseEntity<BookingResponse> confirmBooking(
            @PathVariable int bookingId,
            HttpServletRequest request) {

        String authorization =
                request.getHeader("Authorization");

        return ResponseEntity.ok(
                userService.confirmBooking(
                        bookingId,
                        authorization
                )
        );
    }

    // =========================
    // CANCEL BOOKING
    // =========================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/cancel/{bookingId}")
    public ResponseEntity<BookingResponse> cancelBooking(
            @PathVariable int bookingId,
            HttpServletRequest request) {

        String authorization =
                request.getHeader("Authorization");

        return ResponseEntity.ok(
                userService.cancelBooking(
                        bookingId,
                        authorization
                )
        );
    }

    // =====================================================
    // BOOKING - USERS BY EVENT
    // =====================================================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ORGANIZER')")
    @GetMapping("/displayUsersByEventId/{eventId}")
    public ResponseEntity<List<UserResponse>> displayUsersByEventId(
            @PathVariable Integer eventId) {

        return ResponseEntity.ok(
                userService.displayUsersByEventId(
                        eventId
                )
        );
    }

    // =====================================================
    // EVENT SERVICE
    // =====================================================

    // =========================
    // DISPLAY ALL EVENTS
    // USER + ADMIN
    // =========================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @GetMapping("/events")
    public ResponseEntity<List<Event>> displayEvents(
            HttpServletRequest request) {

        String authorization =
                request.getHeader("Authorization");

        return ResponseEntity.ok(
                userService.displayEvents(
                        authorization
                )
        );
    }

    // =========================
    // DISPLAY EVENT BY ID
    // USER + ADMIN + ORGANIZER
    // =========================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN', 'ORGANIZER')")
    @GetMapping("/displayEventById/{id}")
    public ResponseEntity<Event> displayEventById(
            @PathVariable Integer id,
            HttpServletRequest request) {

        String authorization =
                request.getHeader("Authorization");

        return ResponseEntity.ok(
                userService.displayEventById(
                        id,
                        authorization
                )
        );
    }

    // =========================
    // EVENTS BY PRICE
    // USER + ADMIN ONLY
    // =========================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @GetMapping("/events/price/{price}")
    public ResponseEntity<List<Event>> getEventsByPrice(
            @PathVariable double price,
            HttpServletRequest request) {

        String authorization =
                request.getHeader("Authorization");

        return ResponseEntity.ok(
                userService.getEventsByPrice(
                        price,
                        authorization
                )
        );
    }

    // =========================
    // USERS BY EVENT
    // ORGANIZER ONLY
    // =========================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ORGANIZER')")
    @GetMapping("/events/users/{eventId}")
    public ResponseEntity<List<UserResponse>> getUsersByEventId(
            @PathVariable Integer eventId,
            HttpServletRequest request) {

        String authorization =
                request.getHeader("Authorization");

        return ResponseEntity.ok(
                userService.getUsersByEventId(
                        eventId,
                        authorization
                )
        );
    }
}