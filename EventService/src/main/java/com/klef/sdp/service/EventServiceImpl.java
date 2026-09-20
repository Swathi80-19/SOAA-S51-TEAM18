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
	public EventResponse addEvent(EventRequest e) {
		// TODO Auto-generated method stub
		Event es=Event.builder()
			.eventName(e.getEventName())
			.eventTime(e.getEventTime())
			.totalSeats(e.getTotalSeats())
			.availableSeats(e.getAvailableSeats())
			.description(e.getDescription())
			.eventDate(e.getEventDate())
			.price(e.getPrice())
			.build();
		repo.save(es);
		return mapToResponse(es);
	}
	
	public EventResponse mapToResponse(Event e) {

		return EventResponse.builder()
				.eventId(e.getEventId())
				.eventName(e.getEventName())
				.eventDate(e.getEventDate())
				.eventTime(e.getEventTime())
				.availableSeats(e.getAvailableSeats())
				.price(e.getPrice())
				.totalSeats(e.getTotalSeats())
				.description(e.getDescription()).build();
	}

	@Override
	public EventResponse updateEventById(int eventId,EventRequest e) {
		// TODO Auto-generated method stub
		Event event= repo.findByEventId(eventId).orElseThrow(() ->
								new EventNotFoundException("Event not found"+eventId));

		        event.setEventName(e.getEventName());
		        event.setTotalSeats(e.getTotalSeats());
		        event.setAvailableSeats(e.getAvailableSeats());
		        event.setEventDate(e.getEventDate());
		        event.setEventTime(e.getEventTime());
		        event.setDescription(e.getDescription());
		        event.setPrice(e.getPrice());
		repo.save(event);
		return mapToResponse(event);
		
	}

	@Override
	public void removeEventById(int eventId) {
		// TODO Auto-generated method stub
		Event event= repo.findByEventId(eventId).orElseThrow(() ->
								new EventNotFoundException("Event not found"+eventId));
		repo.delete(event);
		
		System.out.print("Event Deleted Successfully!");
		
		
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
