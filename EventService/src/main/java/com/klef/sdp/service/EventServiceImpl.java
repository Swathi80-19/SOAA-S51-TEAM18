package com.klef.sdp.service;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;

import com.klef.sdp.client.BookingClient;
import com.klef.sdp.dto.EventRequest;
import com.klef.sdp.dto.EventResponse;
import com.klef.sdp.dto.UserResponse;
import com.klef.sdp.entity.Event;
import com.klef.sdp.exception.EventNotFoundException;
import com.klef.sdp.repository.EventRepository;

import jakarta.transaction.Transactional;


@Service
public class EventServiceImpl implements EventService{

	@Override
	public List<EventResponse> findEventsByTime(java.time.LocalTime startTime, java.time.LocalTime endTime) {
		if (startTime == null || endTime == null || startTime.isAfter(endTime)) {
			throw new IllegalArgumentException("Provide a time range with startTime before or equal to endTime");
		}
		return repo.findByEventTimeBetween(startTime, endTime).stream()
				.map(this::mapToResponse).toList();
	}
	
	@Autowired
	private EventRepository repo;
	
	@Autowired
	private BookingClient bookingclient;

	@Autowired
	private CircuitBreakerFactory<?, ?> circuitBreakerFactory;

	@Override
	public EventResponse addEvent(EventRequest e) {

		Event es = Event.builder()
			.eventName(e.getEventName())
			.location(e.getLocation())
			.category(e.getCategory())
			.subcategory(e.getSubcategory())
			.bookingAvailableFrom(e.getBookingAvailableFrom())
			.eventTime(e.getEventTime())
			.totalSeats(e.getTotalSeats())
			.availableSeats(e.getTotalSeats())
			.heldSeats(0)
			.bookedSeats(0)
			.description(e.getDescription())
			.eventDate(e.getEventDate())
			.price(e.getPrice())
			.build();

		Event savedEvent = repo.save(es);

		return mapToResponse(savedEvent);
	}

	public EventResponse mapToResponse(Event e) {
		boolean bookingOpen = e.isBookingOpenAt(java.time.LocalDateTime.now(java.time.ZoneId.of("Asia/Kolkata")));
		return EventResponse.builder()
				.eventId(e.getEventId())
				.eventName(e.getEventName())
				.location(e.getLocation())
				.category(e.getCategory())
				.subcategory(e.getSubcategory())
				.bookingAvailableFrom(e.getBookingAvailableFrom())
				.bookingOpen(bookingOpen)
				.eventDate(e.getEventDate())
				.eventTime(e.getEventTime())
				.createdAt(e.getCreatedAt())
				.updatedAt(e.getUpdatedAt())
				.availableSeats(bookingOpen ? e.getAvailableSeats() : 0)
				.heldSeats(e.getHeldSeats())
				.bookedSeats(e.getBookedSeats())
				.price(e.getPrice())
				.totalSeats(e.getTotalSeats())
				.description(e.getDescription())
				.build();
	}

	@Override
	public EventResponse updateEventById(int eventId,EventRequest e) {
		Event event= repo.findByEventId(eventId).orElseThrow(() ->
								new EventNotFoundException("Event not found"+eventId));

		        event.setEventName(e.getEventName());
		        event.setLocation(e.getLocation());
		        event.setCategory(e.getCategory());
		        event.setSubcategory(e.getSubcategory());
		        event.setBookingAvailableFrom(e.getBookingAvailableFrom());
		        int committedSeats = event.getHeldSeats() + event.getBookedSeats();
		        if (e.getTotalSeats() < committedSeats) {
		            throw new IllegalArgumentException("Capacity cannot be less than held and booked seats.");
		        }
		        event.setTotalSeats(e.getTotalSeats());
		        event.setAvailableSeats(e.getTotalSeats() - committedSeats);
		        event.setEventDate(e.getEventDate());
		        event.setEventTime(e.getEventTime());
		        event.setDescription(e.getDescription());
		        event.setPrice(e.getPrice());
		repo.save(event);
		return mapToResponse(event);
		
	}

	@Override
	public void removeEventById(int eventId) {
		Event event= repo.findByEventId(eventId).orElseThrow(() ->
								new EventNotFoundException("Event not found"+eventId));
		if (event.getHeldSeats() > 0 || event.getBookedSeats() > 0) {
			throw new IllegalArgumentException("Events with held or confirmed tickets cannot be deleted.");
		}
		repo.delete(event);
		
		System.out.print("Event Deleted Successfully!");
		
		
	}

	@Override
	public List<EventResponse> displayEvents() {
		List<Event> events=repo.findAll();
		return events.stream()
				.map(this::mapToResponse)
				.toList();
	}

	@Override
	public EventResponse displayEventById(int eventId) {
		Event event = repo.findByEventId(eventId)
	            .orElseThrow(() ->
	                    new EventNotFoundException("Event not found " + eventId));

		return mapToResponse(event); 
	}
	

	@Override
	@Transactional 
	public boolean holdSeats(int eventId, int seatCount) {

		int updatedRows = repo.holdSeats(eventId, seatCount);

		return updatedRows > 0;
	}

	@Override
	@Transactional
	public boolean confirmSeats(int eventId, int seatCount) {

		int updatedRows = repo.confirmSeats(eventId, seatCount);

		return updatedRows > 0;
	} 

	@Override
	@Transactional
	public boolean releaseHeldSeats(int eventId, int seatCount) {

		int updatedRows = repo.releaseHeldSeats(
			eventId,
			seatCount
		);

		return updatedRows > 0;
	}

	@Override
	@Transactional
	public boolean releaseBookedSeats(int eventId, int seatCount) {

		int updatedRows = repo.releaseBookedSeats(
			eventId,
			seatCount
		);

		return updatedRows > 0;
	}
	
	@Override
	public List<UserResponse> getUsersByEventId(int eventId) {
		return circuitBreakerFactory.create("BookingService").run(
				() -> bookingclient.displayUsersByEventId(eventId),
				throwable -> usersByEventFallback(eventId, throwable));
	}

	public List<UserResponse> usersByEventFallback(int eventId, Throwable throwable) {
		System.out.println("Unable to fetch users for event: " + eventId);
		return List.of();
	}

	@Override
	public List<EventResponse> findEventsByPriceLessThan(double price) {
		
		if (price < 0) {
		    throw new IllegalArgumentException("Price cannot be negative");
		}
		
	    List<Event> e = repo.findByPriceLessThan(price);
	    
	    if (e.isEmpty()) {
	        throw new EventNotFoundException("No events found below price: " + price);
	    }

	    return e.stream()
	            .map(this::mapToResponse)
	            .toList();
	}

	@Override
	public List<EventResponse> findEventsByLocation(String location) {
		if (location == null || location.isBlank()) {
			throw new IllegalArgumentException("Location is required");
		}
		return repo.findByLocationContainingIgnoreCase(location.trim()).stream()
				.map(this::mapToResponse)
				.toList();
	}

	@Override
	public List<EventResponse> findEventsByCategory(String category) {
		if (category == null || category.isBlank()) {
			throw new IllegalArgumentException("Category is required");
		}
		return repo.findByCategoryContainingIgnoreCase(category.trim()).stream()
				.map(this::mapToResponse)
				.toList();
	}

	@Override
	public List<EventResponse> findEventsBySubcategory(String subcategory) {
		if (subcategory == null || subcategory.isBlank()) {
			throw new IllegalArgumentException("Subcategory is required");
		}
		return repo.findBySubcategoryContainingIgnoreCase(subcategory.trim()).stream()
				.map(this::mapToResponse)
				.toList();
	}

} 
