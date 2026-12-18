-- Reset the whole database (also removes tables you created yourself), then reload sample data.
-- Stop the backend before running this file, start it again afterwards.
DROP DATABASE IF EXISTS homenest_db;
CREATE DATABASE homenest_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE homenest_db;

CREATE TABLE rooms (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  room_type VARCHAR(10) NOT NULL,
  nightly_rate INT NOT NULL
);

CREATE TABLE bookings (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  room_id BIGINT NOT NULL,
  guest_name VARCHAR(100) NOT NULL,
  check_in_date DATE NOT NULL,
  check_out_date DATE NOT NULL,
  nightly_rate INT NOT NULL,
  room_charge INT NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'BOOKED',
  change_count INT NOT NULL DEFAULT 0,
  change_fee INT NOT NULL DEFAULT 0,
  cancel_fee INT NOT NULL DEFAULT 0,
  refund_amount INT NOT NULL DEFAULT 0,
  cancelled_date DATE NULL,
  CONSTRAINT fk_bookings_room FOREIGN KEY (room_id) REFERENCES rooms(id)
);

CREATE TABLE booking_date_changes (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  booking_id BIGINT NOT NULL,
  old_check_in_date DATE NOT NULL,
  new_check_in_date DATE NOT NULL,
  notice_days INT NOT NULL,
  fee INT NOT NULL,
  changed_date DATE NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_booking_date_changes_booking FOREIGN KEY (booking_id) REFERENCES bookings(id)
);

-- Default system date (HOMENEST_TODAY): 2026-12-18

INSERT INTO rooms (id, name, room_type, nightly_rate) VALUES
  (1, 'Room 101', 'STANDARD', 400000),
  (2, 'Room 102', 'STANDARD', 450000),
  (3, 'Room 103', 'STANDARD', 500000),
  (4, 'Room 104', 'STANDARD', 550000),
  (5, 'Room 201', 'DELUXE', 800000),
  (6, 'Room 202', 'DELUXE', 850000),
  (7, 'Room 203', 'DELUXE', 900000),
  (8, 'Room 204', 'DELUXE', 1000000);

INSERT INTO bookings (id, room_id, guest_name, check_in_date, check_out_date, nightly_rate, room_charge, status, change_count, change_fee, cancel_fee, refund_amount, cancelled_date) VALUES
  ( 1, 1, 'Nguyen Minh Anh', '2026-12-18', '2026-12-20', 400000, 800000, 'BOOKED', 0, 0, 0, 0, NULL),
  ( 2, 2, 'Tran Quoc Bao', '2026-12-19', '2026-12-21', 450000, 900000, 'BOOKED', 0, 0, 0, 0, NULL),
  ( 3, 5, 'Le Thu Ha', '2026-12-16', '2026-12-19', 800000, 2400000, 'CHECKED_IN', 0, 0, 0, 0, NULL),
  ( 4, 6, 'Pham Gia Huy', '2026-12-17', '2026-12-18', 850000, 850000, 'CHECKED_IN', 0, 0, 0, 0, NULL),
  ( 5, 3, 'Do Hai Nam', '2026-12-27', '2026-12-29', 500000, 1000000, 'BOOKED', 0, 0, 0, 0, NULL),
  ( 6, 4, 'Vo Lan Chi', '2026-12-22', '2026-12-25', 550000, 1650000, 'BOOKED', 0, 0, 0, 0, NULL),
  ( 7, 7, 'Hoang Duc Anh', '2026-12-20', '2026-12-22', 900000, 1800000, 'BOOKED', 0, 0, 0, 0, NULL),
  ( 8, 7, 'Bui Thanh Mai', '2026-12-24', '2026-12-26', 900000, 1800000, 'BOOKED', 0, 0, 0, 0, NULL),
  ( 9, 2, 'Dang Quang Vinh', '2026-12-23', '2026-12-25', 450000, 900000, 'BOOKED', 2, 90000, 0, 0, NULL),
  (10, 8, 'Ngo Bao Chau', '2026-12-15', '2026-12-17', 1000000, 2000000, 'CHECKED_OUT', 0, 0, 0, 0, NULL),
  (11, 1, 'Ly Hoang Yen', '2026-12-22', '2026-12-24', 400000, 800000, 'CANCELLED', 0, 0, 400000, 400000, '2026-12-16'),
  (12, 3, 'Trinh Van Long', '2026-12-20', '2026-12-23', 500000, 1500000, 'BOOKED', 0, 0, 0, 0, NULL),
  (13, 6, 'Mai Phuong Thao', '2026-12-19', '2026-12-20', 850000, 850000, 'BOOKED', 0, 0, 0, 0, NULL),
  (14, 8, 'Cao Minh Tri', '2026-12-17', '2026-12-19', 1000000, 2000000, 'BOOKED', 0, 0, 0, 0, NULL),
  (15, 4, 'Phan Ngoc Han', '2026-12-12', '2026-12-15', 550000, 1650000, 'CHECKED_OUT', 0, 0, 0, 0, NULL),
  (16, 5, 'Duong Thu Trang', '2026-12-10', '2026-12-13', 800000, 2400000, 'CHECKED_OUT', 0, 0, 0, 0, NULL),
  (17, 1, 'Kieu Anh Tuan', '2026-12-14', '2026-12-17', 400000, 1200000, 'CHECKED_OUT', 0, 0, 0, 0, NULL),
  (18, 2, 'Ha Thi Lan', '2026-12-15', '2026-12-16', 450000, 450000, 'CHECKED_OUT', 0, 0, 0, 0, NULL),
  (19, 6, 'Lam Quoc Viet', '2026-12-14', '2026-12-17', 850000, 2550000, 'CANCELLED', 0, 0, 850000, 1700000, '2026-12-10'),
  (20, 5, 'To Gia Bao', '2026-12-27', '2026-12-30', 800000, 2400000, 'BOOKED', 0, 0, 0, 0, NULL),
  (21, 7, 'Luong Thu Trang', '2026-12-28', '2026-12-30', 900000, 1800000, 'CANCELLED', 0, 0, 0, 1800000, '2026-12-16');
