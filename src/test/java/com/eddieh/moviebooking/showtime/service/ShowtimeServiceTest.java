package com.eddieh.moviebooking.showtime.service;

import com.eddieh.moviebooking.cinema.entity.Cinema;
import com.eddieh.moviebooking.cinema.entity.Room;
import com.eddieh.moviebooking.cinema.repository.RoomRepository;
import com.eddieh.moviebooking.common.ConflictException;
import com.eddieh.moviebooking.movie.entity.Movie;
import com.eddieh.moviebooking.movie.entity.MovieStatus;
import com.eddieh.moviebooking.movie.repository.MovieRepository;
import com.eddieh.moviebooking.showtime.dto.req.CreateShowtimeRequest;
import com.eddieh.moviebooking.showtime.dto.res.ShowtimeResponse;
import com.eddieh.moviebooking.showtime.entity.Showtime;
import com.eddieh.moviebooking.showtime.entity.ShowtimeStatus;
import com.eddieh.moviebooking.showtime.repository.ShowtimeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShowtimeServiceTest {
    @Mock private ShowtimeRepository showtimeRepository;
    @Mock private MovieRepository movieRepository;
    @Mock private RoomRepository roomRepository;

    @InjectMocks private ShowtimeService showtimeService;

    @Test
    void create_computesEndTimeFromMovieDuration() {
        Movie movie = Movie.builder().id(1L).title("Dune").durationMinutes(155).status(MovieStatus.NOW_SHOWING).build();
        Cinema cinema = Cinema.builder().id(10L).name("CGV").city("HCMC").build();
        Room room = Room.builder().id(2L).name("Room 1").cinema(cinema).totalSeats(50).build();
        Instant start = Instant.parse("2027-02-01T10:00:00Z");
        Instant expectedEnd = start.plus(Duration.ofMinutes(155));

        when(movieRepository.findById(1L)).thenReturn(Optional.of(movie));
        when(roomRepository.findById(2L)).thenReturn(Optional.of(room));
        when(showtimeRepository.existsOverlapping(2L, start, expectedEnd)).thenReturn(false);
        when(showtimeRepository.save(any(Showtime.class))).thenAnswer(inv -> {
            Showtime s = inv.getArgument(0);
            s.setId(99L);
            return s;
        });

        ShowtimeResponse res = showtimeService.create(
                new CreateShowtimeRequest(1L, 2L, start, new BigDecimal("95000.00")));

        assertThat(res.id()).isEqualTo(99L);
        assertThat(res.endTime()).isEqualTo(expectedEnd);
        assertThat(res.status()).isEqualTo(ShowtimeStatus.SCHEDULED);
    }

    @Test
    void create_overlappingShowtime_throwsConflictException() {
        Movie movie = Movie.builder().id(1L).title("Dune").durationMinutes(120).status(MovieStatus.NOW_SHOWING).build();
        Room room = Room.builder().id(2L).name("Room 1").totalSeats(50).build();
        Instant start = Instant.parse("2027-02-01T10:00:00Z");
        Instant end = start.plus(Duration.ofMinutes(120));

        when(movieRepository.findById(1L)).thenReturn(Optional.of(movie));
        when(roomRepository.findById(2L)).thenReturn(Optional.of(room));
        when(showtimeRepository.existsOverlapping(2L, start, end)).thenReturn(true);

        assertThatThrownBy(() -> showtimeService.create(
                new CreateShowtimeRequest(1L, 2L, start, new BigDecimal("95000.00"))))
                .isInstanceOf(ConflictException.class);
        verify(showtimeRepository, never()).save(any());
    }
}