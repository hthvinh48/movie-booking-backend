package com.eddieh.moviebooking.movie.dto.req;

import com.eddieh.moviebooking.movie.entity.MovieStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record MovieRequest(
        @NotBlank @Size(max = 255) String title,
        String description,
        @NotNull @Positive Integer durationMinutes,
        @Size(max = 100) String genre,
        LocalDate releaseDate,
        @Size(max = 500) String posterUrl,
        @NotNull MovieStatus status
) {
}
