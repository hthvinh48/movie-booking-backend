package com.eddieh.moviebooking.movie.controller;

import com.eddieh.moviebooking.common.PageResponse;
import com.eddieh.moviebooking.movie.dto.res.MovieResponse;
import com.eddieh.moviebooking.movie.entity.MovieStatus;
import com.eddieh.moviebooking.movie.service.MovieService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/movies")
public class MovieController {
    private final MovieService movieService;

    @GetMapping
    public PageResponse<MovieResponse> getMovies(
            @RequestParam(required = false) MovieStatus status,
            @PageableDefault(size = 10, sort = "releaseDate", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return movieService.getMovies(status, pageable);
    }

    @GetMapping("/{id}")
    public MovieResponse getMovieById(@PathVariable Long id) {
        return movieService.getMovieById(id);
    }
}
