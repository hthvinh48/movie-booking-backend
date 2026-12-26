package com.eddieh.moviebooking.cinema.repository;

import com.eddieh.moviebooking.cinema.entity.Seat;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeatRepository extends JpaRepository<Seat, Long> {
}
