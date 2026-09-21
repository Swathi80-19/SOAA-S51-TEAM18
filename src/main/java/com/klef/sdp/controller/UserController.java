package com.klef.sdp.controller;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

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

import com.klef.sdp.client.EventClient;

import com.klef.sdp.dto.AvailabilityResponse;
import com.klef.sdp.dto.BookingResponse;
import com.klef.sdp.dto.HoldRequest;
import com.klef.sdp.dto.LoginRequest;
import com.klef.sdp.dto.LoginResponse;
import com.klef.sdp.dto.RegisterRequest;

import com.klef.sdp.entity.Event;
import com.klef.sdp.entity.User;

import com.klef.sdp.service.UserService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;

    private final EventClient eventClient;

    public UserController(
            UserService userService,
            EventClient eventClient) {

        this.userService = userService;
        this.eventClient = eventClient;
    }

        // REGISTER - PUBLIC
    
    @PostMapping("/register")
    public ResponseEntity<User> register(
            @RequestBody RegisterRequest request) {

        return ResponseEntity.ok(
                userService.register(request)
        );
    }

        // LOGIN - PUBLIC
    
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @RequestBody LoginRequest request) {

        return ResponseEntity.ok(
                userService.login(request)
        );
    }

        // PROFILE - USER + ADMIN
    
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @GetMapping("/profile")
    public ResponseEntity<User> profile(
            Authentication authentication) {

        String email =
                authentication.getName();

        return ResponseEntity.ok(
                userService.getUserByEmail(email)
        );
    }

        // DISPLAY ALL USERS - ADMIN ONLY
    
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/displayAllUsers")
    public ResponseEntity<List<User>> getAllUsers() {

        return ResponseEntity.ok(
                userService.getAllUsers()
        );
    }

        // DISPLAY USER BY ID - ADMIN ONLY
    
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/displayUserById/{id}")
    public ResponseEntity<User> getUserById(
            @PathVariable Integer id) {

        return ResponseEntity.ok(
                userService.getUserById(id)
        );
    }

        // UPDATE USER - USER + ADMIN
    
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @PutMapping("/update/{id}")
    public ResponseEntity<User> updateUserById(
            @PathVariable Integer id,
            @RequestBody User user) {

        return ResponseEntity.ok(
                userService.updateUserById(
                        id,
                        user
                )
        );
    }

        // DELETE USER - USER + ADMIN
    
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @DeleteMapping("/delete/{id}")
    public ResponseEntity<String> deleteUserById(
            @PathVariable Integer id) {

        return ResponseEntity.ok(
                userService.deleteUserById(id)
        );
    }

        // DISPLAY EVENTS - USER + ADMIN
    
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @GetMapping("/displayMyEvents")
    public ResponseEntity<List<Event>>
            displayMyEvents(
                    HttpServletRequest request) {

        String authorization =
                request.getHeader("Authorization");

        return ResponseEntity.ok(
                eventClient.displayEvents(
                        authorization
                )
        );
    }

        // BOOKING SERVICE APIs
    
    // GET BOOKING BY ID

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @GetMapping("/displayBooking/{bookingId}")
    public ResponseEntity<BookingResponse>
            getBookingById(
                    @PathVariable int bookingId) {

        return ResponseEntity.ok(
                userService.getBookingById(
                        bookingId
                )
        );
    }

    // CHECK EVENT AVAILABILITY

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @GetMapping("/availability/{eventId}")
    public ResponseEntity<AvailabilityResponse>
            checkAvailability(
                    @PathVariable int eventId) {

        return ResponseEntity.ok(
                userService.checkAvailability(
                        eventId
                )
        );
    }

    // HOLD SEATS

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @PostMapping("/hold")
    public ResponseEntity<BookingResponse>
            holdSeats(
                    @RequestBody HoldRequest request) {

        return ResponseEntity.ok(
                userService.holdSeats(
                        request
                )
        );
    }

    // CONFIRM BOOKING

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @PostMapping("/confirm/{bookingId}")
    public ResponseEntity<BookingResponse>
            confirmBooking(
                    @PathVariable int bookingId) {

        return ResponseEntity.ok(
                userService.confirmBooking(
                        bookingId
                )
        );
    }

    // CANCEL BOOKING

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @PostMapping("/cancel/{bookingId}")
    public ResponseEntity<BookingResponse>
            cancelBooking(
                    @PathVariable int bookingId) {

        return ResponseEntity.ok(
                userService.cancelBooking(
                        bookingId
                )
        );
    }
}