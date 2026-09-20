package com.klef.sdp.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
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
	
	@NotNull(message="Total Seats is required")
	private int totalSeats;
	
	private int availableSeats;
	
	private LocalDate eventDate;
	
	private LocalTime eventTime;
	
	private String description;
	
	private double price;

}
