package com.klef.sdp.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder 
public class EventResponse {

    private int eventId;
    private LocalDateTime bookingAvailableFrom;
    private Boolean bookingOpen;
	private String eventName;
	private int totalSeats;
	private int availableSeats;
	private int heldSeats;
	private int bookedSeats;
	private LocalDate eventDate;
	private LocalTime eventTime;
	private double price;
	private String description;
	@CreationTimestamp
	private LocalDateTime createdAt;
	@UpdateTimestamp
	private LocalDateTime updatedAt;
    
}
