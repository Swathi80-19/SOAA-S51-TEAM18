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
	@Column(name="event",nullable=false)
	private String eventName;
	
	@NotNull(message="Total Seats is required")
	@Column(nullable=false)
	private int totalSeats;
	
	@Column(nullable=false)
	private int availableSeats;
	
	@Column(nullable=false)
	private LocalDate eventDate;
	
	@Column(name="event_time",nullable=false)
	private LocalTime eventTime;
	
	
	
	@Column(nullable=false)
	private String description;
	
	@Column(nullable=false)
	private double price;
	
	@UpdateTimestamp
	private LocalDateTime updatedAt;

}
