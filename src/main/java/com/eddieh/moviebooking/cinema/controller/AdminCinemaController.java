package com.eddieh.moviebooking.cinema.controller;

import com.eddieh.moviebooking.cinema.dto.req.CinemaRequest;
import com.eddieh.moviebooking.cinema.dto.req.CreateRoomRequest;
import com.eddieh.moviebooking.cinema.dto.res.CinemaResponse;
import com.eddieh.moviebooking.cinema.dto.res.RoomResponse;
import com.eddieh.moviebooking.cinema.service.CinemaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/cinemas")
public class AdminCinemaController {
    private final CinemaService cinemaService;

    @PostMapping
    public ResponseEntity<CinemaResponse> createCinema(@Valid @RequestBody CinemaRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cinemaService.createCinema(req));
    }

    @PostMapping("/{cinemaId}/rooms")
    public ResponseEntity<RoomResponse> createRoom(
            @PathVariable Long cinemaId, @Valid @RequestBody CreateRoomRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cinemaService.createRoom(cinemaId, req));
    }
}
