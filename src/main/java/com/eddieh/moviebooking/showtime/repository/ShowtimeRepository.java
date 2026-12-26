package com.eddieh.moviebooking.showtime.repository;

import com.eddieh.moviebooking.showtime.entity.Showtime;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShowtimeRepository extends JpaRepository<Showtime, Long> {
}
