package com.klef.sdp.service;

import java.util.List;

import com.klef.sdp.dto.EventRequest;
import com.klef.sdp.dto.EventResponse;
import com.klef.sdp.dto.UserResponse;

public interface EventService {

	List<EventResponse> findEventsByTime(java.time.LocalTime startTime, java.time.LocalTime endTime);
	
	EventResponse addEvent(EventRequest e);
	
	EventResponse updateEventById(int eventId,EventRequest e);
	
	void removeEventById(int eventId);
	
	List<EventResponse> displayEvents();
	
	EventResponse displayEventById(int eventId);
	
	List<UserResponse> getUsersByEventId(int eventId);
	
	boolean holdSeats(int eventId, int seatCount); 

	boolean confirmSeats(int eventId, int seatCount); 

	boolean releaseHeldSeats(int eventId, int seatCount);

	boolean releaseBookedSeats(int eventId, int seatCount);
	
	List<EventResponse> findEventsByPriceLessThan(double price);

	List<EventResponse> findEventsByLocation(String location);

	List<EventResponse> findEventsByCategory(String category);

	List<EventResponse> findEventsBySubcategory(String subcategory);
}
