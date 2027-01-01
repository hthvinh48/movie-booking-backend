package com.eddieh.moviebooking.movie.dto.res;

import com.eddieh.moviebooking.movie.entity.Movie;
import com.eddieh.moviebooking.movie.entity.MovieStatus;

import java.time.Instant;
import java.time.LocalDate;

public record MovieResponse(
        Long id,
        String title,
        String description,
        Integer durationMinutes,
        String genre,
        LocalDate releaseDate,
        String posterUrl,
        MovieStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static MovieResponse from(Movie movie) {
        return new MovieResponse(
                movie.getId(),
                movie.getTitle(),
                movie.getDescription(),
                movie.getDurationMinutes(),
                movie.getGenre(),
                movie.getReleaseDate(),
                movie.getPosterUrl(),
                movie.getStatus(),
                movie.getCreatedAt(),
                movie.getUpdatedAt()
        );
    }
}
