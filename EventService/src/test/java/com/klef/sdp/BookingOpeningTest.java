package com.klef.sdp;

import com.klef.sdp.entity.Event;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BookingOpeningTest {
    @Test
    void comparesBothDateAndTimeIncludingOpeningInstant() {
        var opening = LocalDateTime.of(2026, 12, 1, 10, 0);
        var event = Event.builder().bookingAvailableFrom(opening).build();
        assertFalse(event.isBookingOpenAt(opening.minusDays(1).withHour(23)));
        assertFalse(event.isBookingOpenAt(opening.minusSeconds(1)));
        assertTrue(event.isBookingOpenAt(opening));
        assertTrue(event.isBookingOpenAt(opening.plusDays(1).withHour(8)));
    }

    @Test
    void existingEventsWithoutOpeningTimeRemainOpen() {
        assertTrue(new Event().isBookingOpenAt(LocalDateTime.of(2026, 12, 1, 10, 0)));
    }
}
