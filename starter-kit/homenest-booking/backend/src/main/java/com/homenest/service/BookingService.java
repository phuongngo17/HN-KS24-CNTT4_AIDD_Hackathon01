package com.homenest.service;

import com.homenest.dto.CreateBookingRequest;
import com.homenest.exception.ApiException;
import com.homenest.model.Booking;
import com.homenest.model.BookingStatus;
import com.homenest.model.Room;
import com.homenest.repository.BookingRepository;
import com.homenest.repository.RoomRepository;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class BookingService {
  public static final int MAX_NIGHTS = 14;
  private static final List<BookingStatus> ACTIVE_STATUSES = List.of(BookingStatus.BOOKED, BookingStatus.CHECKED_IN);

  private final BookingRepository bookingRepository;
  private final RoomRepository roomRepository;
  private final String configuredToday;

  public BookingService(
      BookingRepository bookingRepository,
      RoomRepository roomRepository,
      @Value("${homenest.today:2026-12-18}") String configuredToday) {
    this.bookingRepository = bookingRepository;
    this.roomRepository = roomRepository;
    this.configuredToday = configuredToday;
  }

  public LocalDate getToday() {
    return LocalDate.parse(configuredToday);
  }

  public LocalDate parseStrictDate(String rawDate, String fieldName) {
    if (rawDate == null || !rawDate.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid YYYY-MM-DD date");
    }
    try {
      return LocalDate.parse(rawDate);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is not a valid calendar date");
    }
  }

  /** A stay covers the nights from check-in up to the night before check-out. Stays overlap when they share a night. */
  public static boolean staysOverlap(LocalDate checkInA, LocalDate checkOutA, LocalDate checkInB, LocalDate checkOutB) {
    return checkInA.isBefore(checkOutB) && checkInB.isBefore(checkOutA);
  }

  public List<Room> listRooms() {
    return roomRepository.findAllByOrderByIdAsc();
  }

  public List<Booking> listBookings(String statusFilter, String dateFilter) {
    BookingStatus status = null;
    if (statusFilter != null && !statusFilter.isEmpty()) {
      try {
        status = BookingStatus.valueOf(statusFilter);
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status filter");
      }
    }
    LocalDate date = null;
    if (dateFilter != null && !dateFilter.isEmpty()) {
      date = parseStrictDate(dateFilter, "date");
    }

    List<Booking> bookings = bookingRepository.findAllByOrderByIdAsc();
    if (status != null) {
      final BookingStatus targetStatus = status;
      bookings = bookings.stream().filter(b -> b.getStatus() == targetStatus).toList();
    }
    if (date != null) {
      final LocalDate targetDate = date;
      bookings = bookings.stream()
          .filter(b -> b.getCheckInDate().isBefore(targetDate) && b.getCheckOutDate().isAfter(targetDate))
          .toList();
    }
    return bookings;
  }

  private boolean hasConflict(Long roomId, LocalDate checkIn, LocalDate checkOut) {
    return bookingRepository.findByRoomIdAndStatusIn(roomId, ACTIVE_STATUSES).stream()
        .anyMatch(other -> staysOverlap(checkIn, checkOut, other.getCheckInDate(), other.getCheckOutDate()));
  }

  public Booking createBooking(CreateBookingRequest request) {
    if (request == null || request.getGuestName() == null || request.getGuestName().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "guestName is required");
    }
    if (request.getRoomId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "roomId is required");
    }
    Room room = roomRepository.findById(request.getRoomId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Room not found"));
    LocalDate checkInDate = parseStrictDate(request.getCheckInDate(), "checkInDate");
    LocalDate checkOutDate = parseStrictDate(request.getCheckOutDate(), "checkOutDate");
    if (checkInDate.isBefore(getToday())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "checkInDate cannot be in the past");
    }
    if (!checkOutDate.isAfter(checkInDate)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "checkOutDate must be after checkInDate");
    }
    long nights = ChronoUnit.DAYS.between(checkInDate, checkOutDate);
    if (nights > MAX_NIGHTS) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "A booking lasts at most 14 nights");
    }
    if (hasConflict(room.getId(), checkInDate, checkOutDate)) {
      throw new ApiException(HttpStatus.CONFLICT, "Room is already booked for these nights");
    }

    Booking booking = new Booking();
    booking.setRoom(room);
    booking.setGuestName(request.getGuestName().trim());
    booking.setCheckInDate(checkInDate);
    booking.setCheckOutDate(checkOutDate);
    booking.setNightlyRate(room.getNightlyRate());
    booking.setRoomCharge((int) nights * room.getNightlyRate());
    booking.setStatus(BookingStatus.BOOKED);
    return bookingRepository.save(booking);
  }
}
