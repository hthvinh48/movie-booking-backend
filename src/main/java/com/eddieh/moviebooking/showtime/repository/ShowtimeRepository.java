package com.eddieh.moviebooking.showtime.repository;

import com.eddieh.moviebooking.showtime.entity.Showtime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface ShowtimeRepository extends JpaRepository<Showtime, Long> {

    @Query("""
        SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END
        FROM Showtime s
        WHERE s.room.id = :roomId
          AND s.status = com.eddieh.moviebooking.showtime.entity.ShowtimeStatus.SCHEDULED
          AND s.startTime < :endTime
          AND s.endTime > :startTime
        """)
    boolean existsOverlapping(
            @Param("roomId") Long roomId,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime
    );

    @Query("""
        SELECT s FROM Showtime s
        JOIN FETCH s.movie
        JOIN FETCH s.room r
        JOIN FETCH r.cinema
        WHERE s.id = :id
        """)
    Optional<Showtime> findDetailById(@Param("id") Long id);

    @Query(
            value = """
            SELECT s FROM Showtime s
            JOIN FETCH s.movie
            JOIN FETCH s.room r
            JOIN FETCH r.cinema
            WHERE s.status = com.eddieh.moviebooking.showtime.entity.ShowtimeStatus.SCHEDULED
              AND (:movieId IS NULL OR s.movie.id = :movieId)
              AND s.startTime >= :from
              AND s.startTime <= :to
            ORDER BY s.startTime ASC
            """,
            countQuery = """
            SELECT COUNT(s) FROM Showtime s
            WHERE s.status = com.eddieh.moviebooking.showtime.entity.ShowtimeStatus.SCHEDULED
              AND (:movieId IS NULL OR s.movie.id = :movieId)
              AND s.startTime >= :from
              AND s.startTime <= :to
            """
    )
    Page<Showtime> search(
            @Param("movieId") Long movieId,
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable pageable
    );
}