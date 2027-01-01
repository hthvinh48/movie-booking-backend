package com.eddieh.moviebooking.showtime.controller;

import com.eddieh.moviebooking.common.PageResponse;
import com.eddieh.moviebooking.showtime.dto.res.ShowtimeResponse;
import com.eddieh.moviebooking.showtime.service.ShowtimeService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/showtimes")
public class ShowtimeController {
    private final ShowtimeService showtimeService;

    @GetMapping
    public PageResponse<ShowtimeResponse> search(
            @RequestParam(required = false) Long movieId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @PageableDefault(size = 10) Pageable pageable
    ) {
        return showtimeService.search(movieId, from, to, pageable);
    }

    @GetMapping("/{id}")
    public ShowtimeResponse getById(@PathVariable Long id) {
        return showtimeService.getById(id);
    }
}
