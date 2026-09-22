package com.klef.sdp.service;

import java.util.List;

import com.klef.sdp.dto.AvailabilityResponse;
import com.klef.sdp.dto.BookingResponse;
import com.klef.sdp.dto.HoldRequest;
import com.klef.sdp.dto.LoginRequest;
import com.klef.sdp.dto.LoginResponse;
import com.klef.sdp.dto.RegisterRequest;
import com.klef.sdp.entity.User;

public interface UserService {

    User register(RegisterRequest request);

    LoginResponse login(LoginRequest request);

    User getUserByEmail(String email);

    User getUserById(Integer id);

    List<User> getAllUsers();

    User updateUserById(Integer id, User user);

    String deleteUserById(Integer id);

    // Booking Service methods
    BookingResponse getBookingById(int bookingId);

    AvailabilityResponse checkAvailability(int eventId);

    BookingResponse holdSeats(HoldRequest request);

    BookingResponse confirmBooking(int bookingId);

    BookingResponse cancelBooking(int bookingId);
}