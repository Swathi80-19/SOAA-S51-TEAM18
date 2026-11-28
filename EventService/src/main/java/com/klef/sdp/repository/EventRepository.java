package com.klef.sdp.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.klef.sdp.entity.Event;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


@Repository
public interface EventRepository extends JpaRepository<Event, Integer>{

	List<Event> findByEventTimeBetween(java.time.LocalTime startTime, java.time.LocalTime endTime);
	
	Optional<Event> findByEventId(int eventId);
	
	List<Event> findByPriceLessThan(double price);

	List<Event> findByLocationContainingIgnoreCase(String location);

	List<Event> findByCategoryContainingIgnoreCase(String category);

	List<Event> findBySubcategoryContainingIgnoreCase(String subcategory);

	@Modifying
	@Query("""
		UPDATE Event e
		SET e.availableSeats = e.availableSeats - :seatCount,
			e.heldSeats = e.heldSeats + :seatCount
		WHERE e.eventId = :eventId
		AND e.availableSeats >= :seatCount
		AND :seatCount > 0
		AND (e.bookingAvailableFrom IS NULL OR e.bookingAvailableFrom <= :requestTime)
	""")
	int holdSeatsAt(
		@Param("eventId") int eventId,
		@Param("seatCount") int seatCount,
		@Param("requestTime") java.time.LocalDateTime requestTime
	);

	default int holdSeats(int eventId, int seatCount) {
		return holdSeatsAt(eventId, seatCount,
				java.time.LocalDateTime.now(java.time.ZoneId.of("Asia/Kolkata")));
	}


	@Modifying
	@Query("""
		UPDATE Event e
		SET e.heldSeats = e.heldSeats - :seatCount,
			e.bookedSeats = e.bookedSeats + :seatCount
		WHERE e.eventId = :eventId
		AND e.heldSeats >= :seatCount
	""")
	int confirmSeats(
		@Param("eventId") int eventId,
		@Param("seatCount") int seatCount
	);
	
	@Modifying
	@Query("""
		UPDATE Event e
		SET e.availableSeats = e.availableSeats + :seatCount,
			e.heldSeats = e.heldSeats - :seatCount
		WHERE e.eventId = :eventId
		AND e.heldSeats >= :seatCount
	""")
	int releaseHeldSeats(
		@Param("eventId") int eventId,
		@Param("seatCount") int seatCount
	); 

	@Modifying
	@Query("""
		UPDATE Event e
		SET e.availableSeats = e.availableSeats + :seatCount,
			e.bookedSeats = e.bookedSeats - :seatCount
		WHERE e.eventId = :eventId
		AND e.bookedSeats >= :seatCount
	""")
	int releaseBookedSeats(
		@Param("eventId") int eventId,
		@Param("seatCount") int seatCount
	);
	
}
