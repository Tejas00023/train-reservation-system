-- Database: train_reservation (already exists on localhost:3306)
USE train_reservation;

-- 1. Users table (stores registered users with salted PBKDF2 password hashes)
CREATE TABLE IF NOT EXISTS users (
    user_id       INT AUTO_INCREMENT PRIMARY KEY,
    full_name     VARCHAR(100) NOT NULL,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    email         VARCHAR(120) NOT NULL UNIQUE,
    phone         VARCHAR(15)  NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2. Trains master table (used to auto-fill train name, route, and base fare)
CREATE TABLE IF NOT EXISTS trains (
    train_number        VARCHAR(10)   PRIMARY KEY,
    train_name          VARCHAR(120)  NOT NULL,
    source_station      VARCHAR(80)   NOT NULL,
    destination_station VARCHAR(80)   NOT NULL,
    departure_time      TIME          NOT NULL,
    arrival_time        TIME          NOT NULL,
    base_fare           DECIMAL(10,2) NOT NULL,
    total_seats         INT           NOT NULL DEFAULT 100
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3. Reservations table (stores confirmed & cancelled tickets)
CREATE TABLE IF NOT EXISTS reservations (
    reservation_id   INT AUTO_INCREMENT PRIMARY KEY,
    pnr_number       VARCHAR(12)  NOT NULL UNIQUE,
    user_id          INT          NOT NULL,
    train_number     VARCHAR(10)  NOT NULL,
    passenger_name   VARCHAR(100) NOT NULL,
    passenger_age    INT          NOT NULL,
    passenger_gender ENUM('Male', 'Female', 'Other') NOT NULL,
    passenger_phone  VARCHAR(15)  NOT NULL,
    class_type       ENUM('SL', '3A', '2A', '1A', 'CC') NOT NULL,
    journey_date     DATE         NOT NULL,
    from_station     VARCHAR(80)  NOT NULL,
    to_station       VARCHAR(80)  NOT NULL,
    seat_number      VARCHAR(15)  NOT NULL,
    fare             DECIMAL(10,2) NOT NULL,
    status           ENUM('CONFIRMED', 'CANCELLED') NOT NULL DEFAULT 'CONFIRMED',
    booked_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    cancelled_at     TIMESTAMP    NULL DEFAULT NULL,

    -- Generated column: 1 for CONFIRMED tickets, NULL for CANCELLED tickets.
    -- Combined with the UNIQUE key below, MySQL guarantees two CONFIRMED tickets
    -- can never hold the same seat on the same train, date, and class, while
    -- allowing cancelled seats to be booked again.
    active_seat_flag TINYINT GENERATED ALWAYS AS (IF(status = 'CONFIRMED', 1, NULL)) STORED,

    CONSTRAINT fk_res_user  FOREIGN KEY (user_id)      REFERENCES users(user_id)       ON DELETE CASCADE,
    CONSTRAINT fk_res_train FOREIGN KEY (train_number) REFERENCES trains(train_number) ON DELETE RESTRICT,
    CONSTRAINT chk_age      CHECK (passenger_age BETWEEN 1 AND 120),
    CONSTRAINT chk_fare     CHECK (fare > 0),

    UNIQUE KEY uq_confirmed_seat (train_number, journey_date, class_type, seat_number, active_seat_flag),
    INDEX idx_res_user (user_id),
    INDEX idx_res_train_date (train_number, journey_date, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Seed sample trains so auto train-name lookup works right away
INSERT IGNORE INTO trains
    (train_number, train_name, source_station, destination_station, departure_time, arrival_time, base_fare, total_seats)
VALUES
    ('12301', 'Howrah Rajdhani Express',    'Howrah Jn',          'New Delhi',          '16:50:00', '10:05:00', 1450.00, 120),
    ('12951', 'Mumbai Rajdhani Express',    'Mumbai Central',     'New Delhi',          '17:00:00', '08:32:00', 1520.00, 120),
    ('12002', 'Bhopal Shatabdi Express',    'New Delhi',          'Rani Kamalapati',    '06:00:00', '14:25:00',  980.00, 100),
    ('12627', 'Karnataka Express',          'Bengaluru City',     'New Delhi',          '19:20:00', '09:00:00', 1100.00, 150),
    ('12860', 'Gitanjali Express',          'Howrah Jn',          'Mumbai CSMT',        '14:05:00', '21:20:00',  850.00, 150),
    ('12423', 'Dibrugarh Rajdhani Express', 'Dibrugarh',          'New Delhi',          '20:35:00', '10:30:00', 1650.00, 120),
    ('22691', 'Bengaluru Rajdhani Express', 'KSR Bengaluru',      'Hazrat Nizamuddin',  '20:00:00', '05:30:00', 1580.00, 120),
    ('12137', 'Punjab Mail',                'Mumbai CSMT',        'Firozpur Cantt',     '19:35:00', '05:10:00',  760.00, 150),
    ('12723', 'Telangana Express',          'Hyderabad Deccan',   'New Delhi',          '06:25:00', '07:55:00',  920.00, 140),
    ('12009', 'Mumbai Central Shatabdi',    'Mumbai Central',     'Ahmedabad Jn',       '06:20:00', '12:45:00',  790.00, 100);
