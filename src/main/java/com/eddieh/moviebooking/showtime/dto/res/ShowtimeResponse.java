package com.eddieh.moviebooking.showtime.dto.res;

import com.eddieh.moviebooking.showtime.entity.Showtime;
import com.eddieh.moviebooking.showtime.entity.ShowtimeStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record ShowtimeResponse(
        Long id,
        Long movieId,
        String movieTitle,
        Long roomId,
        String roomName,
        Long cinemaId,
        String cinemaName,
        String city,
        Instant startTime,
        Instant endTime,
        BigDecimal basePrice,
        ShowtimeStatus status
) {
    public static ShowtimeResponse from(Showtime showtime) {
        return new ShowtimeResponse(
                showtime.getId(),
                showtime.getMovie().getId(),
                showtime.getMovie().getTitle(),
                showtime.getRoom().getId(),
                showtime.getRoom().getName(),
                showtime.getRoom().getCinema().getId(),
                showtime.getRoom().getCinema().getName(),
                showtime.getRoom().getCinema().getCity(),
                showtime.getStartTime(),
                showtime.getEndTime(),
                showtime.getBasePrice(),
                showtime.getStatus()
        );
    }
}
