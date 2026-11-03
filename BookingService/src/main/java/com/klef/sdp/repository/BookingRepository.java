package com.klef.sdp.repository;



import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.klef.sdp.dto.UserResponse;
import com.klef.sdp.entity.Booking;

public interface BookingRepository extends JpaRepository<Booking, Integer> {
	List<Booking> findByUserIdOrderByCreatedAtDesc(int userId);
	


	@Query("SELECT new com.klef.sdp.dto.UserResponse(b.userId, b.bookingStatus) " +
		       "FROM Booking b WHERE b.eventId = :eventId " +
		       "AND b.bookingStatus = com.klef.sdp.entity.BookingStatus.CONFIRMED")
	List<UserResponse> findUsersByEventId(@Param("eventId") int eventId);
}
