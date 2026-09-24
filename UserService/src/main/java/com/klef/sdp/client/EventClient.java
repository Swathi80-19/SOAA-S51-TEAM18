
package com.klef.sdp.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

import com.klef.sdp.dto.UserResponse;
import com.klef.sdp.entity.Event;
import com.klef.sdp.entity.User;

@FeignClient(
        name = "event-service",
        url = "${event.service.url}"
)
public interface EventClient {

    
    @GetMapping("/events/displayEvents")
    List<Event> displayEvents(
            @RequestHeader("Authorization") String authorization
    );

    
    @GetMapping("/events/displayEventById/{id}")
    Event displayEventById(
            @PathVariable("id") Integer id,
            @RequestHeader("Authorization") String authorization
    );

   
    @DeleteMapping("/events/removeEventById/{id}")
    String removeEventById(
            @PathVariable("id") Integer id,
            @RequestHeader("Authorization") String authorization
    );
    
    @GetMapping("/events/events/price/{price}")
    List<Event> getEventsByPrice(
            @PathVariable("price") double price,
            @RequestHeader("Authorization") String authorization
    );

    @GetMapping("/events/users/{eventId}")
    List<UserResponse> getUsersByEventId(
            @PathVariable("eventId") Integer eventId,
            @RequestHeader("Authorization") String authorization
    );
}

