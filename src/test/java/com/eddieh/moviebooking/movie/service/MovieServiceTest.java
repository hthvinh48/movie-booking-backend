package com.eddieh.moviebooking.movie.service;

import com.eddieh.moviebooking.common.ConflictException;
import com.eddieh.moviebooking.movie.dto.req.MovieRequest;
import com.eddieh.moviebooking.movie.dto.res.MovieResponse;
import com.eddieh.moviebooking.movie.entity.Movie;
import com.eddieh.moviebooking.movie.entity.MovieStatus;
import com.eddieh.moviebooking.movie.repository.MovieRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MovieServiceTest {
    @Mock private MovieRepository movieRepository;
    @Mock private StringRedisTemplate redisTemplate;
    @Mock private ValueOperations<String, String> valueOperations;
    @Mock private ObjectMapper objectMapper;

    @InjectMocks private MovieService movieService;

    @Test
    void getMovieById_cacheHit_returnsWithoutQueryingDb() {
        MovieResponse cachedRes = sampleResponse(1L, "Dune");
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("cache:movie:1")).thenReturn("{\"id\":1}");
        when(objectMapper.readValue("{\"id\":1}", MovieResponse.class)).thenReturn(cachedRes);

        MovieResponse res = movieService.getMovieById(1L);

        assertThat(res.title()).isEqualTo("Dune");
        verify(movieRepository, never()).findById(any());
    }

    @Test
    void getMovieById_cacheMiss_queriesDbAndWritesCache() {
        Movie movie = sampleMovie(2L, "Interstellar");
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("cache:movie:2")).thenReturn(null);
        when(movieRepository.findById(2L)).thenReturn(Optional.of(movie));
        when(objectMapper.writeValueAsString(any(MovieResponse.class))).thenReturn("{\"id\":2}");

        MovieResponse res = movieService.getMovieById(2L);

        assertThat(res.title()).isEqualTo("Interstellar");
        verify(movieRepository).findById(2L);
        verify(valueOperations).set(eq("cache:movie:2"), eq("{\"id\":2}"), eq(Duration.ofMinutes(10)));
    }

    @Test
    void update_evictsCacheAfterFlush() {
        Movie movie = sampleMovie(3L, "Old Title");
        when(movieRepository.findById(3L)).thenReturn(Optional.of(movie));
        when(movieRepository.saveAndFlush(movie)).thenReturn(movie);

        MovieResponse res = movieService.update(3L, new MovieRequest(
                "  New Title  ", "Desc", 120, "Sci-Fi",
                LocalDate.of(2026, 12, 1), null, MovieStatus.NOW_SHOWING));

        assertThat(res.title()).isEqualTo("New Title");
        verify(movieRepository).saveAndFlush(movie);
        verify(redisTemplate).delete("cache:movie:3");
    }

    @Test
    void delete_withShowtimeFkViolation_throwsConflictAndDoesNotEvictCache() {
        Movie movie = sampleMovie(4L, "Referenced Movie");
        when(movieRepository.findById(4L)).thenReturn(Optional.of(movie));
        doThrow(new DataIntegrityViolationException("fk_violation")).when(movieRepository).flush();

        assertThatThrownBy(() -> movieService.delete(4L))
                .isInstanceOf(ConflictException.class);
        verify(redisTemplate, never()).delete(anyString());
    }

    private Movie sampleMovie(Long id, String title) {
        return Movie.builder()
                .id(id).title(title).durationMinutes(120)
                .status(MovieStatus.NOW_SHOWING)
                .createdAt(Instant.now()).updatedAt(Instant.now())
                .build();
    }

    private MovieResponse sampleResponse(Long id, String title) {
        return new MovieResponse(id, title, null, 120, null, null, null,
                MovieStatus.NOW_SHOWING, Instant.now(), Instant.now());
    }
}