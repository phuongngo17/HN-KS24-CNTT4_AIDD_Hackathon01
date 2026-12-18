package com.homenest.repository;

import com.homenest.model.BookingDateChange;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingDateChangeRepository extends JpaRepository<BookingDateChange, Long> {
  List<BookingDateChange> findByBookingIdOrderByIdAsc(Long bookingId);

  List<BookingDateChange> findByChangedDate(LocalDate changedDate);
}
