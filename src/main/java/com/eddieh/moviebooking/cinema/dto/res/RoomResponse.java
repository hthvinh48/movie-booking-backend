package com.eddieh.moviebooking.cinema.dto.res;

import com.eddieh.moviebooking.cinema.entity.Room;

import java.time.Instant;

public record RoomResponse(
        Long id,
        Long cinemaId,
        String name,
        Integer totalSeats,
        Instant createdAt
) {
    public static RoomResponse from(Room room) {
        return new RoomResponse(
                room.getId(),
                room.getCinema().getId(),
                room.getName(),
                room.getTotalSeats(),
                room.getCreatedAt()
        );
    }
}
