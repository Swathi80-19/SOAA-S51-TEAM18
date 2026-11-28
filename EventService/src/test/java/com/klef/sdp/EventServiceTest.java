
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
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigurationProperties;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.timelimiter.TimeLimiterRegistry;

import com.klef.sdp.client.BookingClient;
import com.klef.sdp.dto.EventRequest;
import com.klef.sdp.dto.EventResponse;
import com.klef.sdp.dto.UserResponse;
import com.klef.sdp.entity.Event;
import com.klef.sdp.exception.EventNotFoundException;
import com.klef.sdp.repository.EventRepository;
import com.klef.sdp.service.EventServiceImpl;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock
    private EventRepository repo;

    @Mock
    private BookingClient bookingclient;

    private EventServiceImpl eventService;

    @BeforeEach
    void setUp() {

        eventService = new EventServiceImpl();

        ReflectionTestUtils.setField(eventService, "repo", repo);

        ReflectionTestUtils.setField(
                eventService, "bookingclient", bookingclient);

        Resilience4JConfigurationProperties breakerProperties = new Resilience4JConfigurationProperties();
        breakerProperties.setDisableTimeLimiter(true);
        breakerProperties.setDisableThreadPool(true);
        ReflectionTestUtils.setField(eventService, "circuitBreakerFactory",
                new Resilience4JCircuitBreakerFactory(CircuitBreakerRegistry.ofDefaults(),
                        TimeLimiterRegistry.ofDefaults(), null, breakerProperties));
    }

    // Helper methods

    private Event createEvent() {

        return Event.builder()
                .eventId(1)
                .eventName("Music Concert")
                .totalSeats(100)
                .availableSeats(70)
                .heldSeats(10)
                .bookedSeats(20)
                .eventDate(LocalDate.of(2026, 12, 20))
                .eventTime(LocalTime.of(18, 30))
                .price(500.0)
                .description("Live music event")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    private EventRequest createEventRequest() {

        return EventRequest.builder()
                .eventName("Music Concert")
                .totalSeats(100)
                .availableSeats(70)
                .eventDate(LocalDate.of(2026, 12, 20))
                .eventTime(LocalTime.of(18, 30))
                .description("Live music event")
                .price(500.0)
                .build();
    }

    // 1. ADD EVENT

    @Test
    void addEventSuccess() {

        EventRequest request = createEventRequest();

        when(repo.save(any(Event.class)))
                .thenAnswer(invocation -> {
                    Event event = invocation.getArgument(0);
                    event.setEventId(1);
                    return event;
                });

        EventResponse response = eventService.addEvent(request);

        assertNotNull(response);
        assertEquals(1, response.getEventId());
        assertEquals("Music Concert", response.getEventName());
        assertEquals(100, response.getTotalSeats());

        // New event inventory initialization
        assertEquals(100, response.getAvailableSeats());
        assertEquals(0, response.getHeldSeats());
        assertEquals(0, response.getBookedSeats());

        assertEquals(500.0, response.getPrice());

        verify(repo).save(any(Event.class));
    }

    @Test
    void addEventRepositoryException() {

        when(repo.save(any(Event.class)))
                .thenThrow(new RuntimeException("Database error"));

        assertThrows(
                RuntimeException.class,
                () -> eventService.addEvent(createEventRequest()));
    }

    // 2. MAP TO RESPONSE

    @Test
    void mapToResponseSuccess() {

        Event event = createEvent();

        EventResponse response = eventService.mapToResponse(event);

        assertNotNull(response);
        assertEquals(event.getEventId(), response.getEventId());
        assertEquals(event.getEventName(), response.getEventName());
        assertEquals(event.getTotalSeats(), response.getTotalSeats());
        assertEquals(event.getAvailableSeats(), response.getAvailableSeats());
        assertEquals(event.getHeldSeats(), response.getHeldSeats());
        assertEquals(event.getBookedSeats(), response.getBookedSeats());
        assertEquals(event.getEventDate(), response.getEventDate());
        assertEquals(event.getEventTime(), response.getEventTime());
        assertEquals(event.getPrice(), response.getPrice());
        assertEquals(event.getDescription(), response.getDescription());
        assertEquals(event.getCreatedAt(), response.getCreatedAt());
        assertEquals(event.getUpdatedAt(), response.getUpdatedAt());
    }

    // 3. UPDATE EVENT

    @Test
    void updateEventByIdSuccess() {

        Event event = createEvent();
        EventRequest request = EventRequest.builder()
                .eventName("Updated Concert")
                .totalSeats(200)
                .availableSeats(150)
                .eventDate(LocalDate.of(2027, 1, 15))
                .eventTime(LocalTime.of(19, 0))
                .description("Updated description")
                .price(800.0)
                .build();

        when(repo.findByEventId(1))
                .thenReturn(Optional.of(event));

        when(repo.save(any(Event.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        EventResponse response =
                eventService.updateEventById(1, request);

        assertNotNull(response);
        assertEquals("Updated Concert", response.getEventName());
        assertEquals(200, response.getTotalSeats());
        // The existing 10 held and 20 booked seats remain committed.
        assertEquals(170, response.getAvailableSeats());
        assertEquals(800.0, response.getPrice());
        assertEquals("Updated description", response.getDescription());

        verify(repo).findByEventId(1);
        verify(repo).save(event);
    }

    @Test
    void updateEventCannotRemoveCommittedCapacity() {
        Event event = createEvent();
        EventRequest request = createEventRequest();
        request.setTotalSeats(20);
        when(repo.findByEventId(1)).thenReturn(Optional.of(event));

        assertThrows(IllegalArgumentException.class,
                () -> eventService.updateEventById(1, request));
        assertEquals(100, event.getTotalSeats());
        assertEquals(70, event.getAvailableSeats());
        verify(repo, never()).save(any(Event.class));
    }

    @Test
    void updateEventByIdNotFound() {

        when(repo.findByEventId(99))
                .thenReturn(Optional.empty());

        assertThrows(
                EventNotFoundException.class,
                () -> eventService.updateEventById(
                        99, createEventRequest()));

        verify(repo, never()).save(any(Event.class));
    }

    // 4. REMOVE EVENT

    @Test
    void removeEventByIdSuccess() {

        Event event = createEvent();
        event.setHeldSeats(0);
        event.setBookedSeats(0);

        when(repo.findByEventId(1))
                .thenReturn(Optional.of(event));

        assertDoesNotThrow(
                () -> eventService.removeEventById(1));

        verify(repo).delete(event);
    }

    @Test
    void removeEventCannotDeleteReservedTickets() {
        Event event = createEvent();
        when(repo.findByEventId(1)).thenReturn(Optional.of(event));
        assertThrows(IllegalArgumentException.class, () -> eventService.removeEventById(1));
        verify(repo, never()).delete(any(Event.class));
    }

    @Test
    void removeEventByIdNotFound() {

        when(repo.findByEventId(99))
                .thenReturn(Optional.empty());

        assertThrows(
                EventNotFoundException.class,
                () -> eventService.removeEventById(99));

        verify(repo, never()).delete(any(Event.class));
    }

    // 5. DISPLAY ALL EVENTS

    @Test
    void displayEventsSuccess() {

        Event event1 = createEvent();

        Event event2 = Event.builder()
                .eventId(2)
                .eventName("Tech Conference")
                .totalSeats(200)
                .availableSeats(180)
                .heldSeats(10)
                .bookedSeats(10)
                .eventDate(LocalDate.of(2027, 1, 10))
                .eventTime(LocalTime.of(10, 0))
                .price(1000.0)
                .description("Technology conference")
                .build();

        when(repo.findAll())
                .thenReturn(List.of(event1, event2));

        List<EventResponse> response = eventService.displayEvents();

        assertNotNull(response);
        assertEquals(2, response.size());
        assertEquals("Music Concert", response.get(0).getEventName());
        assertEquals("Tech Conference", response.get(1).getEventName());

        verify(repo).findAll();
    }

    @Test
    void displayEventsEmpty() {

        when(repo.findAll()).thenReturn(List.of());

        List<EventResponse> response = eventService.displayEvents();

        assertNotNull(response);
        assertTrue(response.isEmpty());
    }

    // 6. DISPLAY EVENT BY ID

    @Test
    void displayEventByIdSuccess() {

        Event event = createEvent();

        when(repo.findByEventId(1))
                .thenReturn(Optional.of(event));

        EventResponse response = eventService.displayEventById(1);

        assertNotNull(response);
        assertEquals(1, response.getEventId());
        assertEquals("Music Concert", response.getEventName());

        verify(repo).findByEventId(1);
    }

    @Test
    void displayEventByIdNotFound() {

        when(repo.findByEventId(99))
                .thenReturn(Optional.empty());

        assertThrows(
                EventNotFoundException.class,
                () -> eventService.displayEventById(99));
    }

    // 7. HOLD SEATS

    @Test
    void holdSeatsSuccess() {

        when(repo.holdSeats(1, 5)).thenReturn(1);

        boolean result = eventService.holdSeats(1, 5);

        assertTrue(result);

        verify(repo).holdSeats(1, 5);
    }

    @Test
    void holdSeatsInsufficientSeats() {

        when(repo.holdSeats(1, 500)).thenReturn(0);

        boolean result = eventService.holdSeats(1, 500);

        assertFalse(result);

        verify(repo).holdSeats(1, 500);
    }

    @Test
    void holdSeatsZeroUpdatedRows() {

        when(repo.holdSeats(1, 5)).thenReturn(0);

        assertFalse(eventService.holdSeats(1, 5));
    }

    // 8. CONFIRM SEATS

    @Test
    void confirmSeatsSuccess() {

        when(repo.confirmSeats(1, 5)).thenReturn(1);

        boolean result = eventService.confirmSeats(1, 5);

        assertTrue(result);

        verify(repo).confirmSeats(1, 5);
    }

    @Test
    void confirmSeatsFailure() {

        when(repo.confirmSeats(1, 5)).thenReturn(0);

        boolean result = eventService.confirmSeats(1, 5);

        assertFalse(result);
    }

    // 9. RELEASE HELD SEATS

    @Test
    void releaseHeldSeatsSuccess() {

        when(repo.releaseHeldSeats(1, 5)).thenReturn(1);

        boolean result = eventService.releaseHeldSeats(1, 5);

        assertTrue(result);

        verify(repo).releaseHeldSeats(1, 5);
    }

    @Test
    void releaseHeldSeatsFailure() {

        when(repo.releaseHeldSeats(1, 5)).thenReturn(0);

        boolean result = eventService.releaseHeldSeats(1, 5);

        assertFalse(result);
    }

    // 10. RELEASE BOOKED SEATS

    @Test
    void releaseBookedSeatsSuccess() {

        when(repo.releaseBookedSeats(1, 5)).thenReturn(1);

        boolean result = eventService.releaseBookedSeats(1, 5);

        assertTrue(result);

        verify(repo).releaseBookedSeats(1, 5);
    }

    @Test
    void releaseBookedSeatsFailure() {

        when(repo.releaseBookedSeats(1, 5)).thenReturn(0);

        boolean result = eventService.releaseBookedSeats(1, 5);

        assertFalse(result);
    }

    // 11. GET USERS BY EVENT ID

    @Test
    void getUsersByEventIdSuccess() {

        UserResponse user1 = new UserResponse(201, "CONFIRMED");
        UserResponse user2 = new UserResponse(202, "CONFIRMED");

        when(bookingclient.displayUsersByEventId(1))
                .thenReturn(List.of(user1, user2));

        List<UserResponse> response =
                eventService.getUsersByEventId(1);

        assertNotNull(response);
        assertEquals(2, response.size());
        assertEquals(201, response.get(0).getUserId());
        assertEquals(202, response.get(1).getUserId());

        verify(bookingclient).displayUsersByEventId(1);
    }

    @Test
    void getUsersByEventIdEmpty() {

        when(bookingclient.displayUsersByEventId(1))
                .thenReturn(List.of());

        List<UserResponse> response =
                eventService.getUsersByEventId(1);

        assertNotNull(response);
        assertTrue(response.isEmpty());
    }

    @Test
    void getUsersByEventIdClientException() {

        when(bookingclient.displayUsersByEventId(1))
                .thenThrow(new RuntimeException("Booking Service unavailable"));

        assertTrue(eventService.getUsersByEventId(1).isEmpty());
        verify(bookingclient).displayUsersByEventId(1);
    }

    // 12. FIND EVENTS BY PRICE LESS THAN

    @Test
    void findEventsByPriceLessThanSuccess() {

        Event event1 = createEvent();

        Event event2 = Event.builder()
                .eventId(2)
                .eventName("Workshop")
                .totalSeats(50)
                .availableSeats(40)
                .heldSeats(5)
                .bookedSeats(5)
                .eventDate(LocalDate.of(2027, 2, 10))
                .eventTime(LocalTime.of(11, 0))
                .price(300.0)
                .description("Technical workshop")
                .build();

        when(repo.findByPriceLessThan(1000.0))
                .thenReturn(List.of(event1, event2));

        List<EventResponse> response =
                eventService.findEventsByPriceLessThan(1000.0);

        assertNotNull(response);
        assertEquals(2, response.size());
        assertEquals("Music Concert", response.get(0).getEventName());
        assertEquals("Workshop", response.get(1).getEventName());

        verify(repo).findByPriceLessThan(1000.0);
    }

    @Test
    void findEventsByPriceLessThanNegativePrice() {

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.findEventsByPriceLessThan(-100.0));

        verify(repo, never()).findByPriceLessThan(anyDouble());
    }

    @Test
    void findEventsByPriceLessThanNoEventsFound() {

        when(repo.findByPriceLessThan(100.0))
                .thenReturn(List.of());

        assertThrows(
                EventNotFoundException.class,
                () -> eventService.findEventsByPriceLessThan(100.0));
    }

    @Test
    void findEventsByPriceLessThanZero() {

        when(repo.findByPriceLessThan(0.0))
                .thenReturn(List.of());

        assertThrows(
                EventNotFoundException.class,
                () -> eventService.findEventsByPriceLessThan(0.0));

        verify(repo).findByPriceLessThan(0.0);
    }

    @Test
    void findEventsByPriceLessThanRepositoryException() {

        when(repo.findByPriceLessThan(500.0))
                .thenThrow(new RuntimeException("Database error"));

        assertThrows(
                RuntimeException.class,
                () -> eventService.findEventsByPriceLessThan(500.0));
    }
}
