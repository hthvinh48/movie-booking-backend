package com.eddieh.moviebooking.cinema.repository;

import com.eddieh.moviebooking.cinema.entity.Cinema;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CinemaRepository extends JpaRepository<Cinema, Long> {
}
