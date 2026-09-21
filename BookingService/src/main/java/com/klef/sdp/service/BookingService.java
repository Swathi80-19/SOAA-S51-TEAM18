package com.klef.sdp.service;

import com.klef.sdp.dto.AvailabilityResponse;
import com.klef.sdp.dto.BookingResponse;
import com.klef.sdp.dto.HoldRequest;

public interface BookingService {
    
    AvailabilityResponse checkAvailability(int eventId);

    BookingResponse holdSeats(HoldRequest request);

    BookingResponse confirmBooking(int bookingId);

    BookingResponse cancelBooking(int bookingId);

    BookingResponse getBookingById(int bookingId);

    void releaseExpiredHolds(); 
}
