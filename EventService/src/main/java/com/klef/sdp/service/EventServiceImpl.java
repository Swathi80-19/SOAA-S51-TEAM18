package com.klef.sdp.service;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.klef.sdp.dto.EventRequest;
import com.klef.sdp.dto.EventResponse;
import com.klef.sdp.entity.Event;
import com.klef.sdp.exception.EventNotFoundException;
import com.klef.sdp.repository.EventRepository;


@Service
public class EventServiceImpl implements EventService{
	
	@Autowired
	private EventRepository repo;

	@Override
	public EventResponse addEvent(Event e) {
		// TODO Auto-generated method stub
		repo.save(e);
		return mapToResponse(e);
	}
	
	public EventResponse mapToResponse(Event e) {

		return EventResponse.builder()
				.eventId(e.getEventId())
				.eventName(e.getEventName())
				.eventDate(e.getEventDate())
				.eventTime(e.getEventTime())
				.availableSeats(e.getAvailableSeats())
				.price(e.getPrice()).build();
	}

	@Override
	public EventResponse updateEventById(int eventId,EventRequest e) {
		// TODO Auto-generated method stub
		Event event= repo.findByEventId(eventId).orElseThrow(() ->
								new EventNotFoundException("Event not found"+eventId));
		Event updatedEvent = Event.builder()
		        .eventId(event.getEventId())
		        .eventName(e.getEventName())
		        .totalSeats(e.getTotalSeats())
		        .availableSeats(e.getAvailableSeats())
		        .eventDate(e.getEventDate())
		        .eventTime(e.getEventTime())
		        .description(e.getDescription())
		        .price(e.getPrice())
		        .build();
		repo.save(updatedEvent);
		return mapToResponse(updatedEvent);
		
	}

	@Override
	public void removeEventById(int eventId) {
		// TODO Auto-generated method stub
		Event event= repo.findByEventId(eventId).orElseThrow(() ->
								new EventNotFoundException("Event not found"+eventId));
		repo.delete(event);
		
		
	}

	@Override
	public List<EventResponse> displayEvents() {
		// TODO Auto-generated method stub
		List<Event> events=repo.findAll();
		return events.stream()
				.map(this::mapToResponse)
				.toList();
	}

	@Override
	public EventResponse displayEventById(int eventId) {
		// TODO Auto-generated method stub
		Event event = repo.findByEventId(eventId)
	            .orElseThrow(() ->
	                    new EventNotFoundException("Event not found " + eventId));

		return mapToResponse(event); 
	}


	
	

}
