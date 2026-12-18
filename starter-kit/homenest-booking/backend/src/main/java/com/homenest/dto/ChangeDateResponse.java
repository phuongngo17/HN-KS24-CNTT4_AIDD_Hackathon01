package com.homenest.dto;

import com.homenest.model.Booking;
import com.homenest.model.BookingDateChange;
import java.util.List;

public class ChangeDateResponse {
  private final Booking booking;
  private final int fee;
  private final List<BookingDateChange> history;

  public ChangeDateResponse(Booking booking, int fee, List<BookingDateChange> history) {
    this.booking = booking;
    this.fee = fee;
    this.history = history;
  }

  public Booking getBooking() { return booking; }

  public int getFee() { return fee; }

  public List<BookingDateChange> getHistory() { return history; }
}
