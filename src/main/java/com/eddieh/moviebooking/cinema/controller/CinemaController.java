package com.eddieh.moviebooking.cinema.controller;

import com.eddieh.moviebooking.cinema.dto.res.CinemaResponse;
import com.eddieh.moviebooking.cinema.dto.res.RoomResponse;
import com.eddieh.moviebooking.cinema.service.CinemaService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/cinemas")
public class CinemaController {
    private final CinemaService cinemaService;

    @GetMapping
    public List<CinemaResponse> getCinemas(@RequestParam(required = false) String city) {
        return cinemaService.getCinemas(city);
    }

    @GetMapping("/{cinemaId}/rooms")
    public List<RoomResponse> getRooms(@PathVariable Long cinemaId) {
        return cinemaService.getRoomsByCinema(cinemaId);
    }
}
