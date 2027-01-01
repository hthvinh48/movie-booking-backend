-- 1. Movies
CREATE TABLE movies (
    id               BIGSERIAL PRIMARY KEY,
    title            VARCHAR(255) NOT NULL,
    description      TEXT,
    duration_minutes INTEGER      NOT NULL CHECK (duration_minutes > 0),
    genre            VARCHAR(100),
    release_date     DATE,
    poster_url       VARCHAR(500),
    status           VARCHAR(30)  NOT NULL,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_movies_status_release ON movies (status, release_date);

-- 2. Cinemas
CREATE TABLE cinemas (
    id         BIGSERIAL PRIMARY KEY,
    name       VARCHAR(255) NOT NULL,
    address    VARCHAR(500) NOT NULL,
    city       VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_cinemas_city ON cinemas (city);

-- 3. Rooms
CREATE TABLE rooms (
    id          BIGSERIAL PRIMARY KEY,
    cinema_id   BIGINT       NOT NULL REFERENCES cinemas (id),
    name        VARCHAR(100) NOT NULL,
    total_seats INTEGER      NOT NULL CHECK (total_seats > 0),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_rooms_cinema_name UNIQUE (cinema_id, name)
);

-- 4. Seats
CREATE TABLE seats (
    id          BIGSERIAL PRIMARY KEY,
    room_id     BIGINT      NOT NULL REFERENCES rooms (id),
    row_label   VARCHAR(5)  NOT NULL,
    seat_number INTEGER     NOT NULL CHECK (seat_number > 0),
    seat_type   VARCHAR(20) NOT NULL,
    CONSTRAINT uq_seats_room_row_number UNIQUE (room_id, row_label, seat_number)
);

CREATE INDEX idx_seats_room_id ON seats (room_id);

-- 5. ShowTimes
CREATE TABLE showtimes (
    id         BIGSERIAL PRIMARY KEY,
    movie_id   BIGINT         NOT NULL REFERENCES movies (id),
    room_id    BIGINT         NOT NULL REFERENCES rooms (id),
    start_time TIMESTAMPTZ    NOT NULL,
    end_time   TIMESTAMPTZ    NOT NULL,
    base_price NUMERIC(12, 2) NOT NULL CHECK (base_price >= 0),
    status     VARCHAR(20)    NOT NULL,
    created_at TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT chk_showtimes_time_range CHECK (end_time > start_time)
);

CREATE INDEX idx_showtimes_movie_start ON showtimes (movie_id, start_time);
CREATE INDEX idx_showtimes_room_start  ON showtimes (room_id, start_time);