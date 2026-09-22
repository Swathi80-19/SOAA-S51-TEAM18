package com.klef.sdp.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import com.klef.sdp.dto.UserResponse;

@FeignClient(name="BookingService",url="https:localhost:8083/bookings/")
public interface BookingClient {
	
	@GetMapping("/displayUsersByEventId/{eventId}")
	List<UserResponse> displayUsersByEventId(int eventId);
	
	

}
