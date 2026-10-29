package com.klef.sdp.service;

import java.util.List;

import com.klef.sdp.dto.AvailabilityResponse;
import com.klef.sdp.dto.BookingResponse;
import com.klef.sdp.dto.HoldRequest;
import com.klef.sdp.dto.UserResponse;

public interface BookingService {
    
    AvailabilityResponse checkAvailability(int eventId);

    BookingResponse holdSeats(HoldRequest request);

    BookingResponse confirmBooking(int bookingId);

    BookingResponse cancelBooking(int bookingId);

    BookingResponse getBookingById(int bookingId);

    List<BookingResponse> getBookingsByUser(int userId);
    
    List<UserResponse> displayUsersByEventId(int eventId);

    void releaseExpiredHolds(); 
}
