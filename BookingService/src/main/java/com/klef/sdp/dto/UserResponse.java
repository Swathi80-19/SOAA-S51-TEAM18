package com.klef.sdp.dto;

import com.klef.sdp.entity.BookingStatus;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
	
	
	private int userId;
	
    private BookingStatus bookingStatus;
	

}
