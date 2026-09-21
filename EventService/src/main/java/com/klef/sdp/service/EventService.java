package com.klef.sdp.service;

import java.util.List;

import com.klef.sdp.dto.EventRequest;
import com.klef.sdp.dto.EventResponse;

public interface EventService {
	
	EventResponse addEvent(EventRequest e);
	
	EventResponse updateEventById(int eventId,EventRequest e);
	
	void removeEventById(int eventId);
	
	List<EventResponse> displayEvents();
	
	EventResponse displayEventById(int eventId);
	
	boolean holdSeats(int eventId, int seatCount); 

	boolean confirmSeats(int eventId, int seatCount); 

	boolean releaseHeldSeats(int eventId, int seatCount);

	boolean releaseBookedSeats(int eventId, int seatCount);
}
