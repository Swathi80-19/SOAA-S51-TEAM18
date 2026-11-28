package com.klef.sdp.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class EventResponse {

    private int eventId;

    private String eventName;

    private String location;

    private String category;

    private String subcategory;

    private LocalDateTime bookingAvailableFrom;

    private boolean bookingOpen;

    private int totalSeats;

    private int availableSeats;

    private int heldSeats;

    private int bookedSeats;

    private LocalDate eventDate;

    private LocalTime eventTime;

    private double price;

    private String description;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
