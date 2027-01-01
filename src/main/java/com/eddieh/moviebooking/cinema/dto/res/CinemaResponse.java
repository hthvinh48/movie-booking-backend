package com.eddieh.moviebooking.cinema.dto.res;

import com.eddieh.moviebooking.cinema.entity.Cinema;

import java.time.Instant;

public record CinemaResponse(
        Long id,
        String name,
        String address,
        String city,
        Instant createdAt
) {
    public static CinemaResponse from(Cinema cinema) {
        return new CinemaResponse(
                cinema.getId(),
                cinema.getName(),
                cinema.getAddress(),
                cinema.getCity(),
                cinema.getCreatedAt()
        );
    }
}
