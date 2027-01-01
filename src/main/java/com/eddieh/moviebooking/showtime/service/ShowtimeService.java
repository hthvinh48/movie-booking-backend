package com.eddieh.moviebooking.showtime.service;

import com.eddieh.moviebooking.cinema.entity.Room;
import com.eddieh.moviebooking.cinema.repository.RoomRepository;
import com.eddieh.moviebooking.common.ConflictException;
import com.eddieh.moviebooking.common.NotFoundException;
import com.eddieh.moviebooking.common.PageResponse;
import com.eddieh.moviebooking.movie.entity.Movie;
import com.eddieh.moviebooking.movie.repository.MovieRepository;
import com.eddieh.moviebooking.showtime.dto.req.CreateShowtimeRequest;
import com.eddieh.moviebooking.showtime.dto.res.ShowtimeResponse;
import com.eddieh.moviebooking.showtime.entity.Showtime;
import com.eddieh.moviebooking.showtime.entity.ShowtimeStatus;
import com.eddieh.moviebooking.showtime.repository.ShowtimeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class ShowtimeService {
    private static final Duration DEFAULT_SEARCH_WINDOW = Duration.ofDays(30);

    private final ShowtimeRepository showtimeRepository;
    private final MovieRepository movieRepository;
    private final RoomRepository roomRepository;

    @Transactional(readOnly = true)
    public PageResponse<ShowtimeResponse> search(Long movieId, Instant from, Instant to, Pageable pageable) {
        Instant effectiveFrom = (from != null) ? from : Instant.now();
        Instant effectiveTo = (to != null) ? to : effectiveFrom.plus(DEFAULT_SEARCH_WINDOW);
        Page<Showtime> page = showtimeRepository.search(movieId, effectiveFrom, effectiveTo, pageable);
        return PageResponse.from(page.map(ShowtimeResponse::from));
    }

    @Transactional(readOnly = true)
    public ShowtimeResponse getById(Long id) {
        Showtime showtime = showtimeRepository.findDetailById(id).orElseThrow(
                () -> new NotFoundException("Không tìm thấy suất chiếu với id: " + id)
        );
        return ShowtimeResponse.from(showtime);
    }

    @Transactional
    public ShowtimeResponse create(CreateShowtimeRequest req) {
        Movie movie = movieRepository.findById(req.movieId()).orElseThrow(
                () -> new NotFoundException("Không tìm thấy phim với id: " + req.movieId())
        );

        Room room = roomRepository.findById(req.roomId()).orElseThrow(
                () -> new NotFoundException("Không tìm thấy phòng chiếu với id: " + req.roomId())
        );

        Instant endTime = req.startTime().plus(Duration.ofMinutes(movie.getDurationMinutes()));

        if (showtimeRepository.existsOverlapping(room.getId(), req.startTime(), endTime)) {
            throw new ConflictException("Phòng chiếu đã có suất chiếu trong khung giờ này");
        }

        Showtime showtime = Showtime.builder()
                .movie(movie)
                .room(room)
                .startTime(req.startTime())
                .endTime(endTime)
                .basePrice(req.basePrice())
                .status(ShowtimeStatus.SCHEDULED)
                .build();

        Showtime saved = showtimeRepository.save(showtime);
        return ShowtimeResponse.from(saved);
    }

    @Transactional
    public ShowtimeResponse cancel(Long id) {
        Showtime showtime = showtimeRepository.findDetailById(id).orElseThrow(
                () -> new NotFoundException("Không tìm thấy suất chiếu với id: " + id)
        );
        showtime.setStatus(ShowtimeStatus.CANCELLED);
        Showtime saved = showtimeRepository.save(showtime);
        return ShowtimeResponse.from(saved);
    }
}
