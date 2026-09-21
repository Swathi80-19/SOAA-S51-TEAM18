package com.klef.sdp.service;

import java.util.List;

import com.klef.sdp.dto.EventRequest;
import com.klef.sdp.dto.EventResponse;
import com.klef.sdp.entity.Event;

public interface EventService {
	
	EventResponse addEvent(EventRequest e);
	
	EventResponse updateEventById(int eventId,EventRequest e);
	
	void removeEventById(int eventId);
	
	List<EventResponse> displayEvents();
	
	EventResponse displayEventById(int eventId);
	

}
