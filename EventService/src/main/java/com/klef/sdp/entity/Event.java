package com.klef.sdp.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
@Entity
@Builder
@Table(name="event_table")
public class Event {
	
	@Id
	@GeneratedValue(strategy=GenerationType.IDENTITY)
	private int eventId;
	
	@Column(name="event",nullable=false)
	private String eventName;

	private String location;

	private String category;

	private String subcategory;

	// Booking opening time in Asia/Kolkata; null means booking is already open.
	private LocalDateTime bookingAvailableFrom;

	public boolean isBookingOpenAt(LocalDateTime requestTime) {
		return bookingAvailableFrom == null || !requestTime.isBefore(bookingAvailableFrom);
	}
	
	@Column(nullable=false,name="total_seats")
	private int totalSeats;
	
	@Column(name="available_seats",nullable=false)
	@PositiveOrZero(message="Available seats cannot be negative")
	private int availableSeats;
	
	@Column(name="event_date",nullable=false)
	private LocalDate eventDate;
	
	@Column(name="event_time",nullable=false)
	private LocalTime eventTime;
	
	@Column(nullable=false)
	@PositiveOrZero(message="Price cannot be negative")
	private double price;
	
	@Column(nullable=false)
	private String description;

	@Column(name="held_seats", nullable=false)
	private int heldSeats;

	@Column(name="booked_seats", nullable=false)
	private int bookedSeats;
	
	@CreationTimestamp
	private LocalDateTime createdAt;
	
	@UpdateTimestamp
	private LocalDateTime updatedAt;
		
	}


