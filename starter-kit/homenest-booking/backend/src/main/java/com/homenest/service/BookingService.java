package com.homenest.service;

import com.homenest.dto.ChangeDateRequest;
import com.homenest.dto.ChangeDateResponse;
import com.homenest.dto.CreateBookingRequest;
import com.homenest.exception.ApiException;
import com.homenest.model.Booking;
import com.homenest.model.BookingDateChange;
import com.homenest.model.BookingStatus;
import com.homenest.model.Room;
import com.homenest.repository.BookingDateChangeRepository;
import com.homenest.repository.BookingRepository;
import com.homenest.repository.RoomRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {
  public static final int MAX_NIGHTS = 14;
  public static final int MAX_DATE_CHANGES = 2;
  private static final List<BookingStatus> ACTIVE_STATUSES = List.of(BookingStatus.BOOKED, BookingStatus.CHECKED_IN);

  private final BookingRepository bookingRepository;
  private final BookingDateChangeRepository bookingDateChangeRepository;
  private final RoomRepository roomRepository;
  private final String configuredToday;

  public BookingService(
      BookingRepository bookingRepository,
      BookingDateChangeRepository bookingDateChangeRepository,
      RoomRepository roomRepository,
      @Value("${homenest.today:2026-12-18}") String configuredToday) {
    this.bookingRepository = bookingRepository;
    this.bookingDateChangeRepository = bookingDateChangeRepository;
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

  public List<Booking> listBookings(String statusFilter, String dateFilter, String minNightsFilter) {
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
    Integer minNights = null;
    if (minNightsFilter != null && !minNightsFilter.isEmpty()) {
      if (!minNightsFilter.matches("^-?\\d+$")) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "minNights must be an integer >= 1");
      }
      try {
        minNights = Integer.parseInt(minNightsFilter);
      } catch (NumberFormatException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "minNights must be an integer >= 1");
      }
      if (minNights < 1) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "minNights must be an integer >= 1");
      }
    }

    List<Booking> bookings = bookingRepository.findAllByOrderByIdAsc();
    if (status != null) {
      final BookingStatus targetStatus = status;
      bookings = bookings.stream().filter(b -> b.getStatus() == targetStatus).toList();
    }
    if (date != null) {
      final LocalDate targetDate = date;
      bookings = bookings.stream()
          .filter(b -> !b.getCheckInDate().isAfter(targetDate) && b.getCheckOutDate().isAfter(targetDate))
          .toList();
    }
    if (minNights != null) {
      final int targetMinNights = minNights;
      bookings = bookings.stream()
          .filter(b -> ChronoUnit.DAYS.between(b.getCheckInDate(), b.getCheckOutDate()) >= targetMinNights)
          .toList();
    }
    return bookings;
  }

  public Booking checkInBooking(Long bookingId) {
    Booking booking = bookingRepository.findById(bookingId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));
    if (booking.getStatus() != BookingStatus.BOOKED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED bookings can be checked in");
    }
    LocalDate today = getToday();
    if (today.isBefore(booking.getCheckInDate())) {
      throw new ApiException(HttpStatus.CONFLICT, "Cannot check in before check-in date");
    }
    if (!today.isBefore(booking.getCheckOutDate())) {
      throw new ApiException(HttpStatus.CONFLICT, "Cannot check in on or after check-out date");
    }
    booking.setStatus(BookingStatus.CHECKED_IN);
    return bookingRepository.save(booking);
  }

  private int calculatePercentage(int amount, int percent) {
    return BigDecimal.valueOf(amount)
        .multiply(BigDecimal.valueOf(percent))
        .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
        .intValue();
  }

  private boolean hasConflict(Long roomId, LocalDate checkIn, LocalDate checkOut, Long excludeBookingId) {
    return bookingRepository.findByRoomIdAndStatusIn(roomId, ACTIVE_STATUSES).stream()
        .filter(other -> excludeBookingId == null || !other.getId().equals(excludeBookingId))
        .anyMatch(other -> staysOverlap(checkIn, checkOut, other.getCheckInDate(), other.getCheckOutDate()));
  }

  @Transactional
  public ChangeDateResponse changeBookingDate(Long bookingId, ChangeDateRequest request) {
    Booking booking = bookingRepository.findById(bookingId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));
    if (booking.getStatus() != BookingStatus.BOOKED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED bookings can change check-in date");
    }
    LocalDate today = getToday();
    LocalDate oldCheckInDate = booking.getCheckInDate();
    if (oldCheckInDate.isBefore(today)) {
      throw new ApiException(HttpStatus.CONFLICT, "Cannot change date after the check-in date has passed");
    }
    if (booking.getChangeCount() >= MAX_DATE_CHANGES) {
      throw new ApiException(HttpStatus.CONFLICT, "Booking has reached the maximum of 2 date changes");
    }
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "newCheckInDate is required");
    }
    LocalDate newCheckInDate = parseStrictDate(request.getNewCheckInDate(), "newCheckInDate");
    if (newCheckInDate.isBefore(today)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "newCheckInDate cannot be before today");
    }
    if (newCheckInDate.equals(oldCheckInDate)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "newCheckInDate must be different from current checkInDate");
    }

    long nights = ChronoUnit.DAYS.between(oldCheckInDate, booking.getCheckOutDate());
    LocalDate newCheckOutDate = newCheckInDate.plusDays(nights);
    if (hasConflict(booking.getRoom().getId(), newCheckInDate, newCheckOutDate, booking.getId())) {
      throw new ApiException(HttpStatus.CONFLICT, "Room is already booked for the new dates");
    }

    int noticeDays = (int) ChronoUnit.DAYS.between(today, oldCheckInDate);
    int fee;
    if (noticeDays >= 7) {
      fee = 0;
    } else if (noticeDays >= 3) {
      fee = calculatePercentage(booking.getRoomCharge(), 10);
    } else {
      fee = calculatePercentage(booking.getRoomCharge(), 25);
    }

    booking.setCheckInDate(newCheckInDate);
    booking.setCheckOutDate(newCheckOutDate);
    booking.setChangeCount(booking.getChangeCount() + 1);
    booking.setChangeFee(booking.getChangeFee() + fee);
    Booking savedBooking = bookingRepository.save(booking);

    BookingDateChange change = new BookingDateChange();
    change.setBooking(savedBooking);
    change.setOldCheckInDate(oldCheckInDate);
    change.setNewCheckInDate(newCheckInDate);
    change.setNoticeDays(noticeDays);
    change.setFee(fee);
    change.setChangedDate(today);
    bookingDateChangeRepository.save(change);

    List<BookingDateChange> history = bookingDateChangeRepository.findByBookingIdOrderByIdAsc(savedBooking.getId());
    return new ChangeDateResponse(savedBooking, fee, history);
  }

  public List<BookingDateChange> getBookingHistory(Long bookingId) {
    if (!bookingRepository.existsById(bookingId)) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Booking not found");
    }
    return bookingDateChangeRepository.findByBookingIdOrderByIdAsc(bookingId);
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
    if (hasConflict(room.getId(), checkInDate, checkOutDate, null)) {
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
