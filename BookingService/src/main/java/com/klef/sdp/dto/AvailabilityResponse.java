package com.klef.sdp.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder 
public class AvailabilityResponse {

    private int eventId;
    private LocalDateTime bookingAvailableFrom;
    private Boolean bookingOpen;
    private String eventName;
    private int totalSeats;
    private int availableSeats;
    private LocalDate eventDate;
	private LocalTime eventTime;
    private double price;
	private String description;
    private int seatsHeld;
    private int seatsBooked;
    
}
