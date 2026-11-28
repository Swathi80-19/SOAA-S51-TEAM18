package com.klef.sdp.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class EventRequest {
	
	@NotNull(message="Event Name is Mandatory!")
	private String eventName;

	private String location;

	private String category;

	private String subcategory;

	private java.time.LocalDateTime bookingAvailableFrom;
	
	@NotNull(message="Total Seats is required")
	private int totalSeats;
	
	private Integer availableSeats;
	
	private LocalDate eventDate;
	
	private LocalTime eventTime;
	
	private String description;
	
	private double price;

}
