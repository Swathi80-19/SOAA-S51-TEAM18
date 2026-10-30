package com.klef.sdp.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.klef.sdp.entity.Event;

@FeignClient(
        name = "event-service",
        url = "${event.service.url}"
)
public interface EventClient {

    /*
     * USER / ADMIN
     * View all events
     */
    @GetMapping("/events/displayEvents")
    List<Event> displayEvents(
            @RequestHeader("Authorization") String authorization
    );

    /*
     * USER / ADMIN / ORGANIZER
     * View event by ID
     */
    @GetMapping("/events/displayEventById/{id}")
    Event displayEventById(
            @PathVariable("id") Integer id,
            @RequestHeader("Authorization") String authorization
    );

    /*
     * ADMIN
     * Delete event
     */
    @DeleteMapping("/events/removeEventById/{id}")
    String removeEventById(
            @PathVariable("id") Integer id,
            @RequestHeader("Authorization") String authorization
    );
}