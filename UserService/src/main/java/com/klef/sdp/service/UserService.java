package com.klef.sdp.service;

import java.util.List;

import org.springframework.security.core.Authentication;

import com.klef.sdp.dto.AvailabilityResponse;
import com.klef.sdp.dto.BookingResponse;
import com.klef.sdp.dto.HoldRequest;
import com.klef.sdp.dto.LoginRequest;
import com.klef.sdp.dto.LoginResponse;
import com.klef.sdp.dto.RegisterRequest;
import com.klef.sdp.dto.UserResponse;
import com.klef.sdp.entity.Event;
import com.klef.sdp.entity.User;

public interface UserService {

    // =========================
    // USER
    // =========================

    User register(RegisterRequest request);

    LoginResponse login(LoginRequest request);

    User getUserByEmail(String email);

    User getUserById(Integer id);

    List<User> getAllUsers();

    User updateUserById(
            Integer id,
            User updatedUser,
            Authentication authentication
    );

    String deleteUserById(
            Integer id,
            Authentication authentication
    );

    // =========================
    // BOOKING SERVICE
    // =========================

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

    List<UserResponse> displayUsersByEventId(
            Integer eventId
    );

    // =========================
    // EVENT SERVICE
    // =========================

    List<Event> displayEvents(
            String authorization
    );

    Event displayEventById(
            Integer id,
            String authorization
    );

    List<Event> getEventsByPrice(
            double price,
            String authorization
    );

    List<UserResponse> getUsersByEventId(
            Integer eventId,
            String authorization
    );
}