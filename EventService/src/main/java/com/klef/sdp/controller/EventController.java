package com.klef.sdp.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.klef.sdp.dto.EventRequest;
import com.klef.sdp.dto.EventResponse;
import com.klef.sdp.dto.UserResponse;
import com.klef.sdp.service.EventService;

import io.swagger.v3.oas.annotations.Hidden;

@RestController
@RequestMapping("/events")
public class EventController {

	@GetMapping("/search/time")
	public ResponseEntity<List<EventResponse>> findEventsByTime(
			@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.TIME) java.time.LocalTime startTime,
			@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.TIME) java.time.LocalTime endTime) {
		return ResponseEntity.ok(service.findEventsByTime(startTime, endTime));
	}

	@GetMapping("/search/category/{category}")
	public ResponseEntity<List<EventResponse>> findEventsByCategory(@PathVariable String category) {
		return ResponseEntity.ok(service.findEventsByCategory(category));
	}

	@GetMapping("/search/subcategory/{subcategory}")
	public ResponseEntity<List<EventResponse>> findEventsBySubcategory(@PathVariable String subcategory) {
		return ResponseEntity.ok(service.findEventsBySubcategory(subcategory));
	}

	@GetMapping("/search")
	public ResponseEntity<List<EventResponse>> findEventsByLocation(@RequestParam String location) {
		return ResponseEntity.ok(service.findEventsByLocation(location));
	}
	
	@Autowired
    private EventService service;
	
	@GetMapping("/")
	public String home() {
		return "Event Service Project";
	}

	@PostMapping("/addEvent")
	public ResponseEntity<EventResponse> addEvent(@RequestBody EventRequest e){
		return ResponseEntity.ok(service.addEvent(e));
		
	}

	@PutMapping("/updateEventById/{eventId}")
	public ResponseEntity<EventResponse> updateEventById(@PathVariable int eventId, @RequestBody EventRequest e){
		
		return ResponseEntity.ok(service.updateEventById(eventId, e));
		
	}

	@DeleteMapping("/removeEventById/{eventId}")
	public void removeEventById(@PathVariable int eventId){
		
		service.removeEventById(eventId);
		
	}

	@GetMapping("/displayEvents")
	public ResponseEntity<List<EventResponse>> displayEvents(){
		
		return ResponseEntity.ok(service.displayEvents());
		
	}

	@GetMapping("/displayEventById/{eventId}")
	public ResponseEntity<EventResponse> displayEventById(@PathVariable int eventId){
		
		return ResponseEntity.ok(service.displayEventById(eventId));
		
	}

	@Hidden
	@PutMapping("/inventory/hold/{eventId}/{seatCount}")
	public ResponseEntity<Boolean> holdSeats(@PathVariable int eventId, @PathVariable int seatCount) {

		return ResponseEntity.ok(service.holdSeats(eventId, seatCount));
	}

	@Hidden
	@PutMapping("/inventory/confirm/{eventId}/{seatCount}")
	public ResponseEntity<Boolean> confirmSeats(@PathVariable int eventId, @PathVariable int seatCount) {
 
		return ResponseEntity.ok(service.confirmSeats(eventId, seatCount));
	}

	@Hidden
	@PutMapping("/inventory/release-held/{eventId}/{seatCount}")
	public ResponseEntity<Boolean> releaseHeldSeats(@PathVariable int eventId, @PathVariable int seatCount) {

		return ResponseEntity.ok(service.releaseHeldSeats(eventId, seatCount));
	}

	@Hidden
	@PutMapping("/inventory/release-booked/{eventId}/{seatCount}")
	public ResponseEntity<Boolean> releaseBookedSeats(@PathVariable int eventId, @PathVariable int seatCount) {

		return ResponseEntity.ok(service.releaseBookedSeats(eventId, seatCount));
	}
	
	@GetMapping("/users/{eventId}")
	public ResponseEntity<List<UserResponse>> displayUsersByEventId(@PathVariable int eventId) {
	    return ResponseEntity.ok(service.getUsersByEventId(eventId));
	}
	
	@GetMapping("/events/price/{price}")
	public ResponseEntity<List<EventResponse>> findEventsByPriceLessThan(
	        @PathVariable double price) {

	    return ResponseEntity.ok(service.findEventsByPriceLessThan(price));
	}
}
