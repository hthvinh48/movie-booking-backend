package com.eddieh.moviebooking.catalog;

import com.eddieh.moviebooking.cinema.dto.req.CinemaRequest;
import com.eddieh.moviebooking.cinema.dto.req.CreateRoomRequest;
import com.eddieh.moviebooking.cinema.dto.res.CinemaResponse;
import com.eddieh.moviebooking.cinema.dto.res.RoomResponse;
import com.eddieh.moviebooking.cinema.entity.Seat;
import com.eddieh.moviebooking.cinema.entity.SeatType;
import com.eddieh.moviebooking.cinema.repository.SeatRepository;
import com.eddieh.moviebooking.movie.dto.req.MovieRequest;
import com.eddieh.moviebooking.movie.dto.res.MovieResponse;
import com.eddieh.moviebooking.movie.entity.MovieStatus;
import com.eddieh.moviebooking.security.JwtService;
import com.eddieh.moviebooking.showtime.dto.req.CreateShowtimeRequest;
import com.eddieh.moviebooking.showtime.dto.res.ShowtimeResponse;
import com.eddieh.moviebooking.support.AbstractIntegrationTest;
import com.eddieh.moviebooking.user.entity.Role;
import com.eddieh.moviebooking.user.entity.User;
import com.eddieh.moviebooking.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class CatalogControllerIT extends AbstractIntegrationTest {
    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private SeatRepository seatRepository;
    @Autowired private JwtService jwtService;
    @Autowired private StringRedisTemplate redisTemplate;

    @Test
    void catalogFlow_authorizationCachingSeatGenerationAndShowtimeOverlap() throws Exception {
        String adminEmail = "admin-catalog@example.com";
        String userEmail = "user-catalog@example.com";

        userRepository.save(User.builder().email(adminEmail).passwordHash("x").fullName("Admin").role(Role.ADMIN).build());
        userRepository.save(User.builder().email(userEmail).passwordHash("x").fullName("User").role(Role.USER).build());

        String adminToken = jwtService.generateAccessToken(adminEmail, "ADMIN");
        String userToken = jwtService.generateAccessToken(userEmail, "USER");

        MovieRequest movieReq = new MovieRequest(
                "Dune: Part Two", "Sci-fi epic", 166, "Sci-Fi",
                LocalDate.of(2026, 12, 1), "https://example.com/dune.jpg", MovieStatus.NOW_SHOWING);

        // 1. USER thường không được tạo phim -> 403
        mockMvc.perform(post("/api/admin/movies")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(movieReq)))
                .andExpect(status().isForbidden());

        // 2. ADMIN tạo phim -> 201
        MvcResult movieResult = mockMvc.perform(post("/api/admin/movies")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(movieReq)))
                .andExpect(status().isCreated())
                .andReturn();
        MovieResponse movie = objectMapper.readValue(
                movieResult.getResponse().getContentAsString(), MovieResponse.class);

        // 3. Public GET không cần JWT -> 200 & lưu cache Redis
        mockMvc.perform(get("/api/movies/" + movie.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Dune: Part Two"));
        assertThat(redisTemplate.hasKey("cache:movie:" + movie.id())).isTrue();

        // 4. PUT cập nhật phim -> xóa cache Redis
        MovieRequest updatedReq = new MovieRequest(
                "Dune: Part Two (IMAX)", "Sci-fi epic", 166, "Sci-Fi",
                LocalDate.of(2026, 12, 1), "https://example.com/dune.jpg", MovieStatus.NOW_SHOWING);
        mockMvc.perform(put("/api/admin/movies/" + movie.id())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Dune: Part Two (IMAX)"));
        assertThat(redisTemplate.hasKey("cache:movie:" + movie.id())).isFalse();

        // 5. Tạo rạp + phòng (3 hàng x 4 ghế, hàng C là VIP)
        MvcResult cinemaResult = mockMvc.perform(post("/api/admin/cinemas")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CinemaRequest("CGV Landmark", "208 Nguyen Huu Canh", "HCMC"))))
                .andExpect(status().isCreated())
                .andReturn();
        CinemaResponse cinema = objectMapper.readValue(
                cinemaResult.getResponse().getContentAsString(), CinemaResponse.class);

        CreateRoomRequest roomReq = new CreateRoomRequest("Room 1", 3, 4, List.of("c"));
        MvcResult roomResult = mockMvc.perform(post("/api/admin/cinemas/" + cinema.id() + "/rooms")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(roomReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalSeats").value(12))
                .andReturn();
        RoomResponse room = objectMapper.readValue(
                roomResult.getResponse().getContentAsString(), RoomResponse.class);

        List<Seat> seats = seatRepository.findByRoomIdOrderByRowLabelAscSeatNumberAsc(room.id());
        assertThat(seats).hasSize(12);
        assertThat(seats.stream().filter(s -> s.getSeatType() == SeatType.VIP).count()).isEqualTo(4);

        // 6. Tạo trùng tên phòng -> 409
        mockMvc.perform(post("/api/admin/cinemas/" + cinema.id() + "/rooms")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(roomReq)))
                .andExpect(status().isConflict());

        // 7. Tạo suất chiếu -> 201 & trùng giờ -> 409
        Instant start = Instant.now().plus(Duration.ofDays(1)).truncatedTo(ChronoUnit.SECONDS);
        MvcResult showtimeResult = mockMvc.perform(post("/api/admin/showtimes")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateShowtimeRequest(movie.id(), room.id(), start, new BigDecimal("110000.00")))))
                .andExpect(status().isCreated())
                .andReturn();
        ShowtimeResponse showtime = objectMapper.readValue(
                showtimeResult.getResponse().getContentAsString(), ShowtimeResponse.class);

        mockMvc.perform(post("/api/admin/showtimes")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateShowtimeRequest(movie.id(), room.id(),
                                        start.plus(Duration.ofMinutes(60)), new BigDecimal("110000.00")))))
                .andExpect(status().isConflict());

        // 8. Public search suất chiếu (kiểm chứng JPQL JOIN FETCH + countQuery chạy thật)
        mockMvc.perform(get("/api/showtimes").param("movieId", String.valueOf(movie.id())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].movieTitle").value("Dune: Part Two (IMAX)"))
                .andExpect(jsonPath("$.content[0].cinemaName").value("CGV Landmark"));

        // 9. Xóa phim đã có suất chiếu -> 409
        mockMvc.perform(delete("/api/admin/movies/" + movie.id())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // 10. Hủy mềm suất chiếu -> 200 & status CANCELLED
        mockMvc.perform(patch("/api/admin/showtimes/" + showtime.id() + "/cancel")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }
}