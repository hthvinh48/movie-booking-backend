package com.eddieh.moviebooking.cinema.service;

import com.eddieh.moviebooking.cinema.dto.req.CinemaRequest;
import com.eddieh.moviebooking.cinema.dto.req.CreateRoomRequest;
import com.eddieh.moviebooking.cinema.dto.res.CinemaResponse;
import com.eddieh.moviebooking.cinema.dto.res.RoomResponse;
import com.eddieh.moviebooking.cinema.entity.Cinema;
import com.eddieh.moviebooking.cinema.entity.Room;
import com.eddieh.moviebooking.cinema.entity.Seat;
import com.eddieh.moviebooking.cinema.entity.SeatType;
import com.eddieh.moviebooking.cinema.repository.CinemaRepository;
import com.eddieh.moviebooking.cinema.repository.RoomRepository;
import com.eddieh.moviebooking.cinema.repository.SeatRepository;
import com.eddieh.moviebooking.common.ConflictException;
import com.eddieh.moviebooking.common.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CinemaService {
    private final CinemaRepository cinemaRepository;
    private final RoomRepository roomRepository;
    private final SeatRepository seatRepository;

    @Transactional(readOnly = true)
    public List<CinemaResponse> getCinemas(String city) {
        List<Cinema> cinemas = (city == null || city.isBlank())
                ? cinemaRepository.findAll()
                : cinemaRepository.findByCityIgnoreCase(city.trim());
        return cinemas.stream().map(CinemaResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<RoomResponse> getRoomsByCinema(Long cinemaId) {
         if (!cinemaRepository.existsById(cinemaId)) {
            throw new NotFoundException("Không tìm thấy rạp với id: " + cinemaId);
         }
    return roomRepository.findByCinemaId(cinemaId).stream()
            .map(RoomResponse::from)
            .toList();
    }

    @Transactional
    public CinemaResponse createCinema(CinemaRequest req) {
        Cinema cinema = Cinema.builder()
                .name(req.name().trim())
                .address(req.address().trim())
                .city(req.city().trim())
                .build();
        return CinemaResponse.from(cinemaRepository.save(cinema));
    }

    @Transactional
    public RoomResponse createRoom(Long cinemaId, CreateRoomRequest req) {
        Cinema cinema = cinemaRepository.findById(cinemaId).orElseThrow(
                () -> new NotFoundException("Không tìm thấy rạp với id: " + cinemaId)
        );

        String roomName = req.name().trim();
        if (roomRepository.existsByCinemaIdAndNameIgnoreCase(cinemaId, roomName)) {
            throw  new ConflictException("Phòng với tên '" + roomName + "' đã tồn tại trong rạp này.");
        }

        int totalSeats = req.rowCount() * req.seatsPerRow();
        Room room = Room.builder()
                .cinema(cinema)
                .name(roomName)
                .totalSeats(totalSeats)
                .build();

        try {
            room = roomRepository.saveAndFlush(room);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("Phòng '" + roomName + "' đã tồn tại trong rạp này");
        }

        Set<String> vipRows = (req.vipRows() == null) ? Set.of() : req.vipRows().stream()
                .filter(Objects::nonNull)
                .map(r -> r.trim().toUpperCase(Locale.ROOT))
                .collect(Collectors.toSet());

        List<Seat> seats = new ArrayList<>(totalSeats);
        for (int r = 0; r < req.rowCount(); r++) {
            String rowLabel = String.valueOf((char) ('A' + r));
            SeatType seatType = vipRows.contains(rowLabel) ? SeatType.VIP : SeatType.STANDARD;
            for (int n = 1; n <= req.seatsPerRow(); n++) {
                seats.add(Seat.builder()
                        .room(room)
                        .rowLabel(rowLabel)
                        .seatNumber(n)
                        .seatType(seatType)
                        .build());
            }
        }
        seatRepository.saveAll(seats);
        return RoomResponse.from(room);
    }
}
