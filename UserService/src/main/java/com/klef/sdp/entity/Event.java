package com.klef.sdp.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class Event {

    private int eventId;

    private String eventName;

    private int totalSeats;

    private int availableSeats;

    private LocalDate eventDate;

    private LocalTime eventTime;

    private double price;

    private String description;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    public Event() {
    }

    public Event(
            int eventId,
            String eventName,
            int totalSeats,
            int availableSeats,
            LocalDate eventDate,
            LocalTime eventTime,
            double price,
            String description,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        this.eventId = eventId;
        this.eventName = eventName;
        this.totalSeats = totalSeats;
        this.availableSeats = availableSeats;
        this.eventDate = eventDate;
        this.eventTime = eventTime;
        this.price = price;
        this.description = description;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public int getEventId() {
        return eventId;
    }

    public void setEventId(int eventId) {
        this.eventId = eventId;
    }

    public String getEventName() {
        return eventName;
    }

    public void setEventName(String eventName) {
        this.eventName = eventName;
    }

    public int getTotalSeats() {
        return totalSeats;
    }

    public void setTotalSeats(int totalSeats) {
        this.totalSeats = totalSeats;
    }

    public int getAvailableSeats() {
        return availableSeats;
    }

    public void setAvailableSeats(int availableSeats) {
        this.availableSeats = availableSeats;
    }

    public LocalDate getEventDate() {
        return eventDate;
    }

    public void setEventDate(LocalDate eventDate) {
        this.eventDate = eventDate;
    }

    public LocalTime getEventTime() {
        return eventTime;
    }

    public void setEventTime(LocalTime eventTime) {
        this.eventTime = eventTime;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}