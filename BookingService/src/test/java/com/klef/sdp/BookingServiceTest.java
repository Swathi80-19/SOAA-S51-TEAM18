
package com.klef.sdp;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import feign.FeignException;

import com.klef.sdp.client.EventClient;
import com.klef.sdp.dto.*;
import com.klef.sdp.entity.*;
import com.klef.sdp.exception.BookingNotFoundException;
import com.klef.sdp.exception.InsufficientSeatsException;
import com.klef.sdp.repository.BookingRepository;
import com.klef.sdp.repository.SeatHoldRepository;
import com.klef.sdp.service.BookingServiceImpl;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private EventClient eventClient;

    @Mock
    private BookingRepository bookingrepo;

    @Mock
    private SeatHoldRepository seatholdrepo;

    private BookingServiceImpl bookingService;

    @BeforeEach
    void setUp() {

        bookingService = new BookingServiceImpl(eventClient);

        ReflectionTestUtils.setField(
                bookingService, "bookingrepo", bookingrepo);

        ReflectionTestUtils.setField(
                bookingService, "seatholdrepo", seatholdrepo);
    }

    // Helper methods

    private Booking createBooking(BookingStatus status) {

        return Booking.builder()
                .bookingId(1)
                .eventId(101)
                .userId(201)
                .seatsBooked(2)
                .bookingStatus(status)
                .build();
    }

    private SeatHold createSeatHold(HoldStatus status) {

        return SeatHold.builder()
                .holdId(1)
                .bookingId(1)
                .eventId(101)
                .userId(201)
                .seatCount(2)
                .expiresAt(LocalDateTime.now().plusMinutes(5))
                .holdStatus(status)
                .build();
    }

    private HoldRequest createHoldRequest() {

        return HoldRequest.builder()
                .eventId(101)
                .userId(201)
                .seatCount(2)
                .build();
    }

    // 1. CHECK AVAILABILITY

    private FeignException unavailableEventService() {
        FeignException failure = mock(FeignException.class);
        when(failure.status()).thenReturn(503);
        return failure;
    }

    @Test
    void checkAvailabilitySuccess() {

        EventResponse event = EventResponse.builder()
                .eventId(101)
                .eventName("Music Concert")
                .totalSeats(100)
                .availableSeats(70)
                .heldSeats(10)
                .bookedSeats(20)
                .eventDate(LocalDate.now())
                .eventTime(LocalTime.of(18, 30))
                .price(500.0)
                .description("Live music event")
                .build();

        when(eventClient.checkAvailability(101)).thenReturn(event);

        AvailabilityResponse response =
                bookingService.checkAvailability(101);

        assertNotNull(response);
        assertEquals(101, response.getEventId());
        assertEquals("Music Concert", response.getEventName());
        assertEquals(100, response.getTotalSeats());
        assertEquals(70, response.getAvailableSeats());
        assertEquals(10, response.getSeatsHeld());
        assertEquals(20, response.getSeatsBooked());
        assertEquals(500.0, response.getPrice());
        assertEquals("Live music event", response.getDescription());

        verify(eventClient).checkAvailability(101);
    }

    @Test
    void checkAvailabilityFallback() {
        FeignException failure = unavailableEventService();
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> bookingService.eventServiceFallback(101, failure));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
        verifyNoInteractions(bookingrepo, seatholdrepo);
    }

    @Test
    void checkAvailabilityPreservesScheduledBookingOpening() {
        LocalDateTime opening = LocalDateTime.of(2031, 2, 1, 9, 0);
        when(eventClient.checkAvailability(101)).thenReturn(EventResponse.builder()
                .eventId(101).eventName("Scheduled event").totalSeats(100).availableSeats(0)
                .bookingOpen(false).bookingAvailableFrom(opening).build());

        AvailabilityResponse response = bookingService.checkAvailability(101);

        assertEquals(Boolean.FALSE, response.getBookingOpen());
        assertEquals(opening, response.getBookingAvailableFrom());
        assertEquals(0, response.getAvailableSeats());
        verifyNoInteractions(bookingrepo, seatholdrepo);
    }

    // 2. HOLD SEATS

    @Test
    void holdSeatsSuccess() {

        HoldRequest request = createHoldRequest();

        when(eventClient.holdSeats(101, 2)).thenReturn(true);

        when(bookingrepo.save(any(Booking.class)))
                .thenAnswer(invocation -> {
                    Booking booking = invocation.getArgument(0);
                    booking.setBookingId(1);
                    return booking;
                });

        BookingResponse response = bookingService.holdSeats(request);

        assertNotNull(response);
        assertEquals(1, response.getBookingId());
        assertEquals(101, response.getEventId());
        assertEquals(201, response.getUserId());
        assertEquals(2, response.getSeatsBooked());
        assertEquals(BookingStatus.HELD, response.getBookingStatus());

        verify(eventClient).holdSeats(101, 2);
        verify(bookingrepo).save(any(Booking.class));
        verify(seatholdrepo).save(any(SeatHold.class));
    }

    @Test
    void holdSeatsInsufficientSeats() {

        HoldRequest request = createHoldRequest();

        when(eventClient.holdSeats(101, 2)).thenReturn(false);

        assertThrows(
                InsufficientSeatsException.class,
                () -> bookingService.holdSeats(request));

        verify(bookingrepo, never()).save(any(Booking.class));
        verify(seatholdrepo, never()).save(any(SeatHold.class));
    }

    @Test
    void holdSeatsFallback() {
        HoldRequest request = createHoldRequest();
        FeignException failure = unavailableEventService();
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> bookingService.eventServiceFallback(request, failure));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
        verifyNoInteractions(bookingrepo, seatholdrepo);
    }

    // 3. CONFIRM BOOKING

    @Test
    void confirmBookingSuccess() {

        Booking booking = createBooking(BookingStatus.HELD);
        SeatHold hold = createSeatHold(HoldStatus.ACTIVE);

        when(bookingrepo.findById(1))
                .thenReturn(Optional.of(booking));

        when(seatholdrepo.findByBookingIdAndHoldStatus(
                1, HoldStatus.ACTIVE))
                .thenReturn(Optional.of(hold));

        when(eventClient.confirmSeats(101, 2)).thenReturn(true);

        when(bookingrepo.save(any(Booking.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        BookingResponse response = bookingService.confirmBooking(1);

        assertNotNull(response);
        assertEquals(BookingStatus.CONFIRMED, response.getBookingStatus());
        assertEquals(HoldStatus.CONVERTED, hold.getHoldStatus());

        verify(seatholdrepo).save(hold);
        verify(eventClient).confirmSeats(101, 2);
        verify(bookingrepo).save(booking);
    }

    @Test
    void confirmBookingRejectsExpiredHold() {
        Booking booking = createBooking(BookingStatus.HELD);
        SeatHold hold = createSeatHold(HoldStatus.ACTIVE);
        hold.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        when(bookingrepo.findById(1)).thenReturn(Optional.of(booking));
        when(seatholdrepo.findByBookingIdAndHoldStatus(1, HoldStatus.ACTIVE))
                .thenReturn(Optional.of(hold));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> bookingService.confirmBooking(1));
        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals(BookingStatus.HELD, booking.getBookingStatus());
        assertEquals(HoldStatus.ACTIVE, hold.getHoldStatus());
        verifyNoInteractions(eventClient);
        verify(bookingrepo, never()).save(any(Booking.class));
        verify(seatholdrepo, never()).save(any(SeatHold.class));
    }

    @Test
    void confirmBookingNotFound() {

        when(bookingrepo.findById(99))
                .thenReturn(Optional.empty());

        assertThrows(
                BookingNotFoundException.class,
                () -> bookingService.confirmBooking(99));

        verify(eventClient, never()).confirmSeats(anyInt(), anyInt());
    }

    @Test
    void confirmBookingWrongStatus() {

        Booking booking = createBooking(BookingStatus.CANCELLED);

        when(bookingrepo.findById(1))
                .thenReturn(Optional.of(booking));

        assertThrows(
                RuntimeException.class,
                () -> bookingService.confirmBooking(1));

        verify(seatholdrepo, never())
                .findByBookingIdAndHoldStatus(anyInt(), any());

        verify(eventClient, never()).confirmSeats(anyInt(), anyInt());
    }

    @Test
    void confirmBookingActiveHoldNotFound() {

        Booking booking = createBooking(BookingStatus.HELD);

        when(bookingrepo.findById(1))
                .thenReturn(Optional.of(booking));

        when(seatholdrepo.findByBookingIdAndHoldStatus(
                1, HoldStatus.ACTIVE))
                .thenReturn(Optional.empty());

        assertThrows(
                RuntimeException.class,
                () -> bookingService.confirmBooking(1));

        verify(eventClient, never()).confirmSeats(anyInt(), anyInt());
    }

    @Test
    void confirmBookingEventServiceReturnsFalse() {

        Booking booking = createBooking(BookingStatus.HELD);
        SeatHold hold = createSeatHold(HoldStatus.ACTIVE);

        when(bookingrepo.findById(1))
                .thenReturn(Optional.of(booking));

        when(seatholdrepo.findByBookingIdAndHoldStatus(
                1, HoldStatus.ACTIVE))
                .thenReturn(Optional.of(hold));

        when(eventClient.confirmSeats(101, 2)).thenReturn(false);

        assertThrows(
                RuntimeException.class,
                () -> bookingService.confirmBooking(1));

        assertEquals(HoldStatus.CONVERTED, hold.getHoldStatus());

        verify(bookingrepo, never()).save(any(Booking.class));
    }

    @Test
    void confirmBookingFallback() {
        FeignException failure = unavailableEventService();
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> bookingService.eventServiceFallback1(1, failure));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
        verifyNoInteractions(bookingrepo, seatholdrepo);
    }

    // 4. CANCEL BOOKING

    @Test
    void cancelHeldBookingSuccess() {

        Booking booking = createBooking(BookingStatus.HELD);
        SeatHold hold = createSeatHold(HoldStatus.ACTIVE);

        when(bookingrepo.findById(1))
                .thenReturn(Optional.of(booking));

        when(seatholdrepo.findByBookingIdAndHoldStatus(
                1, HoldStatus.ACTIVE))
                .thenReturn(Optional.of(hold));

        when(eventClient.releaseHeldSeats(101, 2)).thenReturn(true);

        when(bookingrepo.save(any(Booking.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        BookingResponse response = bookingService.cancelBooking(1);

        assertNotNull(response);
        assertEquals(BookingStatus.CANCELLED, response.getBookingStatus());
        assertEquals(HoldStatus.RELEASED, hold.getHoldStatus());

        verify(eventClient).releaseHeldSeats(101, 2);
        verify(seatholdrepo).save(hold);
        verify(bookingrepo).save(booking);
    }

    @Test
    void cancelConfirmedBookingSuccess() {

        Booking booking = createBooking(BookingStatus.CONFIRMED);

        when(bookingrepo.findById(1))
                .thenReturn(Optional.of(booking));

        when(eventClient.releaseBookedSeats(101, 2)).thenReturn(true);

        when(bookingrepo.save(any(Booking.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        BookingResponse response = bookingService.cancelBooking(1);

        assertNotNull(response);
        assertEquals(BookingStatus.CANCELLED, response.getBookingStatus());

        verify(eventClient).releaseBookedSeats(101, 2);
        verify(seatholdrepo, never()).save(any(SeatHold.class));
        verify(bookingrepo).save(booking);
    }

    @Test
    void cancelBookingNotFound() {

        when(bookingrepo.findById(99))
                .thenReturn(Optional.empty());

        assertThrows(
                BookingNotFoundException.class,
                () -> bookingService.cancelBooking(99));
    }

    @Test
    void cancelAlreadyCancelledBooking() {

        Booking booking = createBooking(BookingStatus.CANCELLED);

        when(bookingrepo.findById(1))
                .thenReturn(Optional.of(booking));

        assertThrows(
                RuntimeException.class,
                () -> bookingService.cancelBooking(1));

        verify(eventClient, never()).releaseHeldSeats(anyInt(), anyInt());
        verify(eventClient, never()).releaseBookedSeats(anyInt(), anyInt());
    }

    @Test
    void cancelHeldBookingActiveHoldNotFound() {

        Booking booking = createBooking(BookingStatus.HELD);

        when(bookingrepo.findById(1))
                .thenReturn(Optional.of(booking));

        when(seatholdrepo.findByBookingIdAndHoldStatus(
                1, HoldStatus.ACTIVE))
                .thenReturn(Optional.empty());

        assertThrows(
                RuntimeException.class,
                () -> bookingService.cancelBooking(1));

        verify(eventClient, never()).releaseHeldSeats(anyInt(), anyInt());
    }

    @Test
    void cancelHeldBookingReleaseFails() {

        Booking booking = createBooking(BookingStatus.HELD);
        SeatHold hold = createSeatHold(HoldStatus.ACTIVE);

        when(bookingrepo.findById(1))
                .thenReturn(Optional.of(booking));

        when(seatholdrepo.findByBookingIdAndHoldStatus(
                1, HoldStatus.ACTIVE))
                .thenReturn(Optional.of(hold));

        when(eventClient.releaseHeldSeats(101, 2)).thenReturn(false);

        assertThrows(
                RuntimeException.class,
                () -> bookingService.cancelBooking(1));

        verify(seatholdrepo, never()).save(any(SeatHold.class));
        verify(bookingrepo, never()).save(any(Booking.class));
    }

    @Test
    void cancelConfirmedBookingReleaseFails() {

        Booking booking = createBooking(BookingStatus.CONFIRMED);

        when(bookingrepo.findById(1))
                .thenReturn(Optional.of(booking));

        when(eventClient.releaseBookedSeats(101, 2)).thenReturn(false);

        assertThrows(
                RuntimeException.class,
                () -> bookingService.cancelBooking(1));

        verify(bookingrepo, never()).save(any(Booking.class));
    }

    @Test
    void cancelExpiredBooking() {

        Booking booking = createBooking(BookingStatus.EXPIRED);

        when(bookingrepo.findById(1))
                .thenReturn(Optional.of(booking));

        assertThrows(
                RuntimeException.class,
                () -> bookingService.cancelBooking(1));

        verify(eventClient, never()).releaseHeldSeats(anyInt(), anyInt());
        verify(eventClient, never()).releaseBookedSeats(anyInt(), anyInt());
    }

    // 5. GET BOOKING BY ID

    @Test
    void getBookingByIdSuccess() {

        Booking booking = createBooking(BookingStatus.CONFIRMED);

        when(bookingrepo.findById(1))
                .thenReturn(Optional.of(booking));

        BookingResponse response = bookingService.getBookingById(1);

        assertNotNull(response);
        assertEquals(1, response.getBookingId());
        assertEquals(101, response.getEventId());
        assertEquals(201, response.getUserId());
        assertEquals(2, response.getSeatsBooked());
        assertEquals(BookingStatus.CONFIRMED, response.getBookingStatus());

        verify(bookingrepo).findById(1);
    }

    @Test
    void getBookingByIdNotFound() {

        when(bookingrepo.findById(99))
                .thenReturn(Optional.empty());

        assertThrows(
                BookingNotFoundException.class,
                () -> bookingService.getBookingById(99));

        verify(bookingrepo).findById(99);
    }

    // 6. RELEASE EXPIRED HOLDS

    @Test
    void releaseExpiredHoldsSuccess() {

        SeatHold hold = createSeatHold(HoldStatus.ACTIVE);
        Booking booking = createBooking(BookingStatus.HELD);

        when(seatholdrepo.findByHoldStatusAndExpiresAtBefore(
                eq(HoldStatus.ACTIVE), any(LocalDateTime.class)))
                .thenReturn(List.of(hold));

        when(bookingrepo.findById(1))
                .thenReturn(Optional.of(booking));

        when(eventClient.releaseHeldSeats(101, 2)).thenReturn(true);

        bookingService.releaseExpiredHolds();

        assertEquals(HoldStatus.EXPIRED, hold.getHoldStatus());
        assertEquals(BookingStatus.EXPIRED, booking.getBookingStatus());

        verify(seatholdrepo).save(hold);
        verify(bookingrepo).save(booking);
    }

    @Test
    void releaseExpiredHoldsBookingNotFound() {

        SeatHold hold = createSeatHold(HoldStatus.ACTIVE);

        when(seatholdrepo.findByHoldStatusAndExpiresAtBefore(
                eq(HoldStatus.ACTIVE), any(LocalDateTime.class)))
                .thenReturn(List.of(hold));

        when(bookingrepo.findById(1))
                .thenReturn(Optional.empty());

        bookingService.releaseExpiredHolds();

        verify(eventClient, never()).releaseHeldSeats(anyInt(), anyInt());
        verify(seatholdrepo, never()).save(any(SeatHold.class));
    }

    @Test
    void releaseExpiredHoldsEventServiceReturnsFalse() {

        SeatHold hold = createSeatHold(HoldStatus.ACTIVE);
        Booking booking = createBooking(BookingStatus.HELD);

        when(seatholdrepo.findByHoldStatusAndExpiresAtBefore(
                eq(HoldStatus.ACTIVE), any(LocalDateTime.class)))
                .thenReturn(List.of(hold));

        when(bookingrepo.findById(1))
                .thenReturn(Optional.of(booking));

        when(eventClient.releaseHeldSeats(101, 2)).thenReturn(false);

        bookingService.releaseExpiredHolds();

        assertEquals(HoldStatus.ACTIVE, hold.getHoldStatus());
        assertEquals(BookingStatus.HELD, booking.getBookingStatus());

        verify(seatholdrepo, never()).save(any(SeatHold.class));
        verify(bookingrepo, never()).save(any(Booking.class));
    }

    @Test
    void releaseExpiredHoldsNoExpiredHolds() {

        when(seatholdrepo.findByHoldStatusAndExpiresAtBefore(
                eq(HoldStatus.ACTIVE), any(LocalDateTime.class)))
                .thenReturn(List.of());

        assertDoesNotThrow(() -> bookingService.releaseExpiredHolds());

        verify(bookingrepo, never()).findById(anyInt());
    }

    @Test
    void releaseExpiredHoldsFallback() {

        assertDoesNotThrow(
                () -> bookingService.eventServiceFallback(
                        new RuntimeException("Service unavailable")));
    }

    // 7. DISPLAY USERS BY EVENT ID

    @Test
    void displayUsersByEventIdSuccess() {

        UserResponse user = mock(UserResponse.class);

        when(bookingrepo.findUsersByEventId(101))
                .thenReturn(List.of(user));

        List<UserResponse> response =
                bookingService.displayUsersByEventId(101);

        assertNotNull(response);
        assertEquals(1, response.size());
        assertSame(user, response.get(0));

        verify(bookingrepo).findUsersByEventId(101);
    }

    @Test
    void displayUsersByEventIdEmpty() {

        when(bookingrepo.findUsersByEventId(101))
                .thenReturn(List.of());

        List<UserResponse> response =
                bookingService.displayUsersByEventId(101);

        assertNotNull(response);
        assertTrue(response.isEmpty());
    }

    @Test
    void displayUsersByEventIdFallback() {

        List<UserResponse> response =
                bookingService.usersByEventFallback(
                        101, new RuntimeException("Service unavailable"));

        assertNotNull(response);
        assertTrue(response.isEmpty());
    }
}
