package com.klef.sdp.controller;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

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
import org.springframework.web.bind.annotation.RequestHeader;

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

import io.swagger.v3.oas.annotations.Operation;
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

    // =========================================================
    // REGISTER
    // =========================================================

   
    @PostMapping("/register")
    public ResponseEntity<User> register(
            @Valid @RequestBody RegisterRequest request) {

        return ResponseEntity.ok(
                userService.register(request)
        );
    }

    // =========================================================
    // LOGIN
    // =========================================================

   
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request) {

        return ResponseEntity.ok(
                userService.login(request)
        );
    }

    // =========================================================
    // PROFILE
    // =========================================================

  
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

    // =========================================================
    // DISPLAY ALL USERS
    // ADMIN ONLY
    // =========================================================


    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/displayAllUsers")
    public ResponseEntity<List<User>> getAllUsers() {

        return ResponseEntity.ok(
                userService.getAllUsers()
        );
    }

    // =========================================================
    // DISPLAY USER BY ID
    // ADMIN ONLY
    // =========================================================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/displayUserById/{id}")
    public ResponseEntity<User> getUserById(
            @PathVariable Integer id) {

        return ResponseEntity.ok(
                userService.getUserById(id)
        );
    }

    // =========================================================
    // UPDATE USER
    // =========================================================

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

    // =========================================================
    // DELETE USER
    // =========================================================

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

    // =========================================================
    // VIEW EVENTS
    // USER / ORGANIZER / ADMIN
    // =========================================================

   
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize(
            "hasAnyRole('USER','ORGANIZER','ADMIN')"
    )
    @GetMapping("/displayEvents")
    public ResponseEntity<List<Event>> displayEvents(
            HttpServletRequest request) {

        String authorization =
                request.getHeader("Authorization");

        return ResponseEntity.ok(
                eventClient.displayEvents(
                        authorization
                )
        );
    }

    // =========================================================
    // VIEW EVENT BY ID
    // =========================================================

   
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize(
            "hasAnyRole('USER','ORGANIZER','ADMIN')"
    )
    @GetMapping("/displayEvent/{id}")
    public ResponseEntity<Event> displayEventById(
            @PathVariable Integer id,
            HttpServletRequest request) {

        String authorization =
                request.getHeader("Authorization");

        return ResponseEntity.ok(
                eventClient.displayEventById(
                        id,
                        authorization
                )
        );
    }

    // =========================================================
    // DISPLAY BOOKING
    // =========================================================

  
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize(
            "hasAnyRole('USER','ORGANIZER','ADMIN')"
    )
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

    // =========================================================
    // CHECK AVAILABILITY
    // =========================================================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize(
            "hasAnyRole('USER','ORGANIZER','ADMIN')"
    )
    @GetMapping("/availability/{eventId}")
    public ResponseEntity<AvailabilityResponse>
    checkAvailability(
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

    // =========================================================
    // HOLD SEATS
    // USER / ADMIN
    // =========================================================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize(
            "hasAnyRole('USER','ADMIN')"
    )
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

    // =========================================================
    // CONFIRM BOOKING
    // USER / ADMIN
    // =========================================================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize(
            "hasAnyRole('USER','ADMIN')"
    )
    @PostMapping("/confirm/{bookingId}")
    public ResponseEntity<BookingResponse>
    confirmBooking(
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

    // =========================================================
    // CANCEL BOOKING
    // USER / ADMIN
    // =========================================================

    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize(
            "hasAnyRole('USER','ADMIN')"
    )
    @PostMapping("/cancel/{bookingId}")
    public ResponseEntity<BookingResponse>
    cancelBooking(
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
    
   
}