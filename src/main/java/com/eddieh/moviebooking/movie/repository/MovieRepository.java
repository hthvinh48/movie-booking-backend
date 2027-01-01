package com.eddieh.moviebooking.movie.repository;

import com.eddieh.moviebooking.movie.entity.Movie;
import com.eddieh.moviebooking.movie.entity.MovieStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovieRepository extends JpaRepository<Movie, Long> {
    Page<Movie> findByStatus(MovieStatus status, Pageable pageable);
}
