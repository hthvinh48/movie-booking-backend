package com.eddieh.moviebooking.showtime.dto.req;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.Instant;

public record CreateShowtimeRequest(
        @NotNull Long movieId,
        @NotNull Long roomId,
        @NotNull @Future Instant startTime,
        @NotNull @PositiveOrZero BigDecimal basePrice
) {
}
