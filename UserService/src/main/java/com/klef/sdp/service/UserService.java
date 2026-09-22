package com.klef.sdp.service;

import java.util.List;

import org.springframework.security.core.Authentication;

import com.klef.sdp.dto.AvailabilityResponse;
import com.klef.sdp.dto.BookingResponse;
import com.klef.sdp.dto.HoldRequest;
import com.klef.sdp.dto.LoginRequest;
import com.klef.sdp.dto.LoginResponse;
import com.klef.sdp.dto.RegisterRequest;
import com.klef.sdp.entity.User;

public interface UserService {

    // =========================================================
    // AUTHENTICATION
    // =========================================================

    User register(RegisterRequest request);

    LoginResponse login(LoginRequest request);

    // =========================================================
    // USER
    // =========================================================

    User getUserByEmail(String email);

    User getUserById(Integer id);

    List<User> getAllUsers();

    User updateUserById(
            Integer id,
            User user,
            Authentication authentication
    );

    String deleteUserById(
            Integer id,
            Authentication authentication
    );

    // =========================================================
    // BOOKING
    // =========================================================

    BookingResponse getBookingById(
            int bookingId,
            String authorization
    );

    AvailabilityResponse checkAvailability(
            int eventId,
            String authorization
    );

    BookingResponse holdSeats(
            HoldRequest request,
            String authorization
    );

    BookingResponse confirmBooking(
            int bookingId,
            String authorization
    );

    BookingResponse cancelBooking(
            int bookingId,
            String authorization
    );
    
    
}