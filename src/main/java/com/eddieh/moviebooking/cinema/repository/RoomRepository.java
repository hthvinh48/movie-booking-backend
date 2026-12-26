package com.eddieh.moviebooking.cinema.repository;

import com.eddieh.moviebooking.cinema.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomRepository extends JpaRepository<Room, Long> {
}
