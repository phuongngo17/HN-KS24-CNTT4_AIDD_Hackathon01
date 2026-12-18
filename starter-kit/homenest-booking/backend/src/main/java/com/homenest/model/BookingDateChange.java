package com.homenest.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "booking_date_changes")
public class BookingDateChange {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(
      name = "booking_id",
      nullable = false,
      foreignKey = @ForeignKey(name = "fk_booking_date_changes_booking"))
  @JsonIgnore
  private Booking booking;

  @Column(name = "booking_id", insertable = false, updatable = false)
  private Long bookingId;

  @Column(name = "old_check_in_date", nullable = false)
  private LocalDate oldCheckInDate;

  @Column(name = "new_check_in_date", nullable = false)
  private LocalDate newCheckInDate;

  @Column(name = "notice_days", nullable = false)
  private int noticeDays;

  @Column(name = "fee", nullable = false)
  private int fee;

  @Column(name = "changed_date", nullable = false)
  private LocalDate changedDate;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  @PrePersist
  protected void onCreate() {
    if (this.createdAt == null) {
      this.createdAt = LocalDateTime.now();
    }
  }

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }

  public Booking getBooking() { return booking; }
  public void setBooking(Booking booking) {
    this.booking = booking;
    this.bookingId = booking != null ? booking.getId() : null;
  }

  @JsonProperty("bookingId")
  public Long getBookingId() {
    return bookingId != null ? bookingId : (booking != null ? booking.getId() : null);
  }

  public LocalDate getOldCheckInDate() { return oldCheckInDate; }
  public void setOldCheckInDate(LocalDate oldCheckInDate) { this.oldCheckInDate = oldCheckInDate; }

  public LocalDate getNewCheckInDate() { return newCheckInDate; }
  public void setNewCheckInDate(LocalDate newCheckInDate) { this.newCheckInDate = newCheckInDate; }

  public int getNoticeDays() { return noticeDays; }
  public void setNoticeDays(int noticeDays) { this.noticeDays = noticeDays; }

  public int getFee() { return fee; }
  public void setFee(int fee) { this.fee = fee; }

  public LocalDate getChangedDate() { return changedDate; }
  public void setChangedDate(LocalDate changedDate) { this.changedDate = changedDate; }

  public LocalDateTime getCreatedAt() { return createdAt; }
  public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
