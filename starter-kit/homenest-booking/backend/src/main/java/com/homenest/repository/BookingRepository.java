package com.homenest.repository;

import com.homenest.model.Booking;
import com.homenest.model.BookingStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, Long> {
  List<Booking> findAllByOrderByIdAsc();

  List<Booking> findByRoomIdAndStatusIn(Long roomId, List<BookingStatus> statuses);
}
