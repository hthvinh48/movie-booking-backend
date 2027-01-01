package com.eddieh.moviebooking.movie.service;

import com.eddieh.moviebooking.common.ConflictException;
import com.eddieh.moviebooking.common.NotFoundException;
import com.eddieh.moviebooking.common.PageResponse;
import com.eddieh.moviebooking.movie.dto.req.MovieRequest;
import com.eddieh.moviebooking.movie.dto.res.MovieResponse;
import com.eddieh.moviebooking.movie.entity.Movie;
import com.eddieh.moviebooking.movie.entity.MovieStatus;
import com.eddieh.moviebooking.movie.repository.MovieRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;

@Service
@RequiredArgsConstructor
@Slf4j
public class MovieService {
    private static final String CACHE_KEY_PREFIX = "cache:movie:";
    private static final Duration CACHE_TTL = Duration.ofMinutes(10);

    private final MovieRepository movieRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public PageResponse<MovieResponse> getMovies(MovieStatus status, Pageable pageable) {
        Page<Movie> page = (status == null)
                ? movieRepository.findAll(pageable)
                : movieRepository.findByStatus(status, pageable);

        return PageResponse.from(page.map(MovieResponse::from));
    }

    @Transactional(readOnly = true)
    public MovieResponse getMovieById(Long id) {
        // To check whether data was already in cache
        String key = CACHE_KEY_PREFIX + id;

        try {
            String cached = redisTemplate.opsForValue().get(key);
            if (cached != null) {
                return objectMapper.readValue(cached, MovieResponse.class);
            }
        } catch (Exception e) {
            log.warn("Failed to read movie cache for key={}", key, e);
        }

        // To get movie by ID and convert it to response
        Movie movie = findMovieOrThrow(id);
        MovieResponse response = MovieResponse.from(movie);


        // To write data into redis storage for faster data getting next time
        try {
            redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(response), CACHE_TTL);
        } catch (Exception e) {
            log.warn("Failed to write movie cache for key={}", key, e);
        }

        return response;
    }

    @Transactional
    public MovieResponse create(MovieRequest req) {
        Movie movie = Movie.builder()
                .title(req.title().trim())
                .description(req.description())
                .durationMinutes(req.durationMinutes())
                .genre(req.genre())
                .releaseDate(req.releaseDate())
                .posterUrl(req.posterUrl())
                .status(req.status())
                .build();
        return MovieResponse.from(movieRepository.save(movie));
    }

    @Transactional
    public MovieResponse update(Long id, MovieRequest req) {
        Movie movie = findMovieOrThrow(id);
        movie.setTitle(req.title().trim());
        movie.setDescription(req.description());
        movie.setDurationMinutes(req.durationMinutes());
        movie.setGenre(req.genre());
        movie.setReleaseDate(req.releaseDate());
        movie.setPosterUrl(req.posterUrl());
        movie.setStatus(req.status());

        Movie saved = movieRepository.saveAndFlush(movie);
        evictCache(id);
        return MovieResponse.from(saved);
    }

    @Transactional
    public void delete(Long id) {
        Movie movie = findMovieOrThrow(id);

        try {
            movieRepository.delete(movie);
            movieRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("Không thể xóa phim đã có suất chiếu");
        }

        evictCache(id);
    }

    private Movie findMovieOrThrow(Long id) {
        return movieRepository.findById(id).orElseThrow(() -> new NotFoundException("Không tìm thấy phim với id: " + id));
    }

    private void evictCache(Long id) {
        try {
            redisTemplate.delete(CACHE_KEY_PREFIX + id);
        } catch (Exception e) {
            log.warn("Failed to evict movie cache for id={}", id, e);
        }
    }
}
