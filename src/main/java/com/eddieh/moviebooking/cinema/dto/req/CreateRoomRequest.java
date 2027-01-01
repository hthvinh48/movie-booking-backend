package com.eddieh.moviebooking.cinema.dto.req;

import jakarta.validation.constraints.*;

import java.util.List;

public record CreateRoomRequest(
    @NotBlank @Size(max = 100) String name,
    @NotNull @Min(1) @Max(26) Integer rowCount,
    @NotNull @Min(1) @Max(50) Integer seatsPerRow,
    List<String> vipRows
) {
}
