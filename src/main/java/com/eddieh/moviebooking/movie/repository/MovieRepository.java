package com.eddieh.moviebooking.movie.repository;

import com.eddieh.moviebooking.movie.entity.Movie;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovieRepository extends JpaRepository<Movie, Long> {
}
