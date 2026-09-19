package com.klef.sdp.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.klef.sdp.dto.EventResponse;
import com.klef.sdp.entity.Event;


@Repository
public interface EventRepository extends JpaRepository<Event, Integer>{
	
	Optional<Event> findByEventId(int eventId);



	
	
	

}
