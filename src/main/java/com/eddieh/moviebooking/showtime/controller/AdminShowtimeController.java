package com.eddieh.moviebooking.showtime.controller;

import com.eddieh.moviebooking.showtime.dto.req.CreateShowtimeRequest;
import com.eddieh.moviebooking.showtime.dto.res.ShowtimeResponse;
import com.eddieh.moviebooking.showtime.service.ShowtimeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/showtimes")
public class AdminShowtimeController {
    private final ShowtimeService showtimeService;

    @PostMapping
    public ResponseEntity<ShowtimeResponse> create(@Valid @RequestBody CreateShowtimeRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(showtimeService.create(req));
    }

    @PatchMapping("/{id}/cancel")
    public ShowtimeResponse cancel(@PathVariable Long id) {
        return showtimeService.cancel(id);
    }
}
