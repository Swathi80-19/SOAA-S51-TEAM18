package com.klef.sdp.service;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.klef.sdp.client.EventClient;
import com.klef.sdp.dto.AvailabilityResponse;
import com.klef.sdp.dto.BookingResponse;
import com.klef.sdp.dto.EventResponse;
import com.klef.sdp.dto.HoldRequest;
import com.klef.sdp.dto.UserResponse;
import com.klef.sdp.entity.Booking;
import com.klef.sdp.entity.BookingStatus;
import com.klef.sdp.entity.HoldStatus;
import com.klef.sdp.entity.SeatHold;
import com.klef.sdp.exception.BookingNotFoundException;
import com.klef.sdp.exception.InsufficientSeatsException;
import com.klef.sdp.repository.BookingRepository;
import com.klef.sdp.repository.SeatHoldRepository;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    private final EventClient eventClient;

    @Autowired
    private BookingRepository bookingrepo;

    @Autowired
    private SeatHoldRepository seatholdrepo;

    @Override
    @CircuitBreaker(
        name = "EventService",
        fallbackMethod = "eventServiceFallback"
    )
    public AvailabilityResponse checkAvailability(int eventId) {
        EventResponse inventory = eventClient.checkAvailability(eventId);

        return AvailabilityResponse.builder()
                .eventId(inventory.getEventId())
                .bookingAvailableFrom(inventory.getBookingAvailableFrom())
                .bookingOpen(inventory.getBookingOpen())
                .totalSeats(inventory.getTotalSeats())
                .availableSeats(inventory.getAvailableSeats())
                .eventName(inventory.getEventName())
                .eventDate(inventory.getEventDate())
                .eventTime(inventory.getEventTime())
                .price(inventory.getPrice())
                .description(inventory.getDescription())
                .seatsHeld(inventory.getHeldSeats())
                .seatsBooked(inventory.getBookedSeats())
                .build();
    }

    @Override
    @Transactional
    @CircuitBreaker(
        name = "EventService",
        fallbackMethod = "eventServiceFallback"
    )
    public BookingResponse holdSeats(HoldRequest request) {
        //atomically hold the requested seats
        boolean seatsHeld = eventClient.holdSeats(
            request.getEventId(),
            request.getSeatCount()
        );

        //if no rows were updated, seats are unavailable
        if (!seatsHeld) {
            throw new InsufficientSeatsException("Not enough seats are available");
        }

        //create the booking
        Booking booking = Booking.builder()
            .userId(request.getUserId())
            .eventId(request.getEventId())
            .seatsBooked(request.getSeatCount())
            .bookingStatus(BookingStatus.HELD)
            .build();

        booking = bookingrepo.save(booking);

        //create the temporary hold
        SeatHold seatHold = SeatHold.builder()
            .bookingId(booking.getBookingId())
            .eventId(request.getEventId())
            .userId(request.getUserId())
            .seatCount(request.getSeatCount())
            .expiresAt(LocalDateTime.now().plusMinutes(5))
            .holdStatus(HoldStatus.ACTIVE)
            .build();

        seatholdrepo.save(seatHold);

        return  BookingResponse.builder()
            .bookingId(booking.getBookingId())
            .eventId(booking.getEventId())
            .userId(booking.getUserId())
            .seatsBooked(booking.getSeatsBooked())
            .bookingStatus(booking.getBookingStatus())
            .createdAt(timestampWithOffset(booking.getCreatedAt()))
            .updatedAt(timestampWithOffset(booking.getUpdatedAt()))
            .build();
    }

    @Override
    @Transactional
    @CircuitBreaker(
        name = "EventService",
        fallbackMethod = "eventServiceFallback1"
    )
    public BookingResponse confirmBooking(int bookingId) {
        Booking booking = bookingrepo.findById(bookingId)
            .orElseThrow(() ->
                new BookingNotFoundException("Booking Not Found"));

        if (booking.getBookingStatus() != BookingStatus.HELD){
            throw new RuntimeException("Booking not in HELD state.");
        }

        SeatHold seatHold = seatholdrepo.findByBookingIdAndHoldStatus(bookingId, HoldStatus.ACTIVE)
            .orElseThrow(() ->
                new RuntimeException("Active seat hold not found"));

        if (!seatHold.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This seat hold has expired. Please book again.");
        }

        seatHold.setHoldStatus(HoldStatus.CONVERTED);
        seatholdrepo.save(seatHold);

        boolean seatsConfirmed = eventClient.confirmSeats(
            booking.getEventId(),
            booking.getSeatsBooked()
        );

        if (!seatsConfirmed) {
            throw new RuntimeException(
                "Unable to confirm seats in EventService"
            );
        }

        booking.setBookingStatus(BookingStatus.CONFIRMED);

        booking = bookingrepo.save(booking);

        return BookingResponse.builder()
            .bookingId(booking.getBookingId())
            .eventId(booking.getEventId())
            .userId(booking.getUserId())
            .seatsBooked(booking.getSeatsBooked())
            .bookingStatus(booking.getBookingStatus())
            .createdAt(timestampWithOffset(booking.getCreatedAt()))
            .updatedAt(timestampWithOffset(booking.getUpdatedAt()))
            .build();
    }

    @Override
    @Transactional
    @CircuitBreaker(
        name = "EventService",
        fallbackMethod = "eventServiceFallback1"
    )
    public BookingResponse cancelBooking(int bookingId) {

        Booking booking = bookingrepo.findById(bookingId)
            .orElseThrow(() ->
                new BookingNotFoundException("Booking not found."));

        if (booking.getBookingStatus() == BookingStatus.CANCELLED) {
            throw new RuntimeException("Booking already cancelled.");
        }

        int seats = booking.getSeatsBooked();

        if (booking.getBookingStatus() == BookingStatus.HELD) {

            SeatHold seatHold = seatholdrepo
                .findByBookingIdAndHoldStatus(
                    bookingId,
                    HoldStatus.ACTIVE
                )
                .orElseThrow(() ->
                    new RuntimeException("Active seat hold not found"));

            boolean released = eventClient.releaseHeldSeats(
                booking.getEventId(),
                seats
            );

            if (!released) {
                throw new RuntimeException(
                    "Unable to release held seats in EventService"
                );
            }

            seatHold.setHoldStatus(HoldStatus.RELEASED);
            seatholdrepo.save(seatHold);

        } else if (booking.getBookingStatus() == BookingStatus.CONFIRMED) {

            boolean released = eventClient.releaseBookedSeats(
                booking.getEventId(),
                seats
            );

            if (!released) {
                throw new RuntimeException(
                    "Unable to release booked seats in EventService"
                );
            }

        } else {
            throw new RuntimeException(
                "Only HELD or CONFIRMED bookings can be cancelled"
            );
        }

        booking.setBookingStatus(BookingStatus.CANCELLED);

        booking = bookingrepo.save(booking);

        return BookingResponse.builder()
            .bookingId(booking.getBookingId())
            .eventId(booking.getEventId())
            .userId(booking.getUserId())
            .seatsBooked(booking.getSeatsBooked())
            .bookingStatus(booking.getBookingStatus())
            .createdAt(timestampWithOffset(booking.getCreatedAt()))
            .updatedAt(timestampWithOffset(booking.getUpdatedAt()))
            .build();
    }

    @Override
    public BookingResponse getBookingById(int bookingId) {
        Booking booking = bookingrepo.findById(bookingId)
            .orElseThrow(() ->
                new BookingNotFoundException("Booking Not Found."));

        return BookingResponse.builder()
            .bookingId(booking.getBookingId())
            .eventId(booking.getEventId())
            .userId(booking.getUserId())
            .seatsBooked(booking.getSeatsBooked())
            .bookingStatus(booking.getBookingStatus())
            .createdAt(timestampWithOffset(booking.getCreatedAt()))
            .updatedAt(timestampWithOffset(booking.getUpdatedAt()))
            .build();
    }

    @Override
    @Transactional
    @CircuitBreaker(
        name = "EventService",
        fallbackMethod = "eventServiceFallback"
    )
    public void releaseExpiredHolds() {

        List<SeatHold> expiredHolds =
            seatholdrepo.findByHoldStatusAndExpiresAtBefore(
                HoldStatus.ACTIVE,
                LocalDateTime.now()
            );

        for (SeatHold seatHold : expiredHolds) {

            Booking booking = bookingrepo.findById(
                seatHold.getBookingId()
            ).orElse(null);

            if (booking == null) {
                continue;
            }

            boolean released = eventClient.releaseHeldSeats(
                seatHold.getEventId(),
                seatHold.getSeatCount()
            );

            if (!released) {
                continue;
            }

            seatHold.setHoldStatus(HoldStatus.EXPIRED);
            seatholdrepo.save(seatHold);

            booking.setBookingStatus(BookingStatus.EXPIRED);
            bookingrepo.save(booking);
        }
    }

    @Override
    public List<BookingResponse> getBookingsByUser(int userId) {
        return bookingrepo.findByUserIdOrderByCreatedAtDesc(userId).stream()
            .map(booking -> BookingResponse.builder()
                .bookingId(booking.getBookingId()).eventId(booking.getEventId())
                .userId(booking.getUserId()).seatsBooked(booking.getSeatsBooked())
                .bookingStatus(booking.getBookingStatus()).createdAt(timestampWithOffset(booking.getCreatedAt()))
                .updatedAt(timestampWithOffset(booking.getUpdatedAt())).build())
            .toList();
    }

    private OffsetDateTime timestampWithOffset(LocalDateTime timestamp) {
        // Persistence timestamps use the server's local clock. Include its offset
        // in the API so browsers interpret them as the same instant everywhere.
        return timestamp == null ? null : timestamp.atZone(ZoneId.systemDefault()).toOffsetDateTime();
    }

    private RuntimeException eventFailure(Throwable throwable) {
        if (throwable instanceof FeignException exception) {
            if (exception.status() == 404) {
                return new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found.");
            }
            return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "EventService is unavailable. Please try again shortly.", exception);
        }
        if (throwable instanceof CallNotPermittedException) {
            return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "EventService is recovering. Please try again shortly.", throwable);
        }
        if (throwable instanceof RuntimeException exception) return exception;
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "EventService is unavailable.", throwable);
    }

    // Fallback for checkAvailability
    public AvailabilityResponse eventServiceFallback(int eventId, Throwable throwable) {
        System.out.println("================================");
        System.out.println("Event Service is unavailable! Fallback for checkAvailability executed.");
        System.out.println("================================");
        throw eventFailure(throwable);
    }

    // Fallback for holdSeats
    public BookingResponse eventServiceFallback(HoldRequest request, Throwable throwable) {
        System.out.println("================================");
        System.out.println("Event Service is unavailable! Fallback for holdSeats executed.");
        System.out.println("================================");
        throw eventFailure(throwable);
    }

    // Fallback for confirmBooking and cancelBooking
    public BookingResponse eventServiceFallback1(int bookingId, Throwable throwable) {
        System.out.println("================================");
        System.out.println("Event Service is unavailable! Fallback for confirm/cancel booking executed.");
        System.out.println("================================");
        throw eventFailure(throwable);
    }

    // Fallback for releaseExpiredHolds
    public void eventServiceFallback(Throwable throwable) {
        System.out.println("================================");
        System.out.println("Event Service is unavailable! Fallback for releaseExpiredHolds executed.");
        System.out.println("================================");
    }
    @CircuitBreaker(
    	    name = "BookingService",
    	    fallbackMethod = "usersByEventFallback"
    	)
    @Override
    public List<UserResponse> displayUsersByEventId(int eventId) {
        return bookingrepo.findUsersByEventId(eventId);
    }
    public List<UserResponse> usersByEventFallback(int eventId, Throwable throwable) {
        System.out.println("Unable to fetch users for event: " + eventId);

        return new ArrayList<>();
    }
 }
