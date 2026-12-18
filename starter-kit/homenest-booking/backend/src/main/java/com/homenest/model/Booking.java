package com.homenest.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "bookings")
public class Booking {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.EAGER, optional = false)
  @JoinColumn(name = "room_id", nullable = false)
  private Room room;

  @Column(name = "guest_name", nullable = false, length = 100)
  private String guestName;

  @Column(name = "check_in_date", nullable = false)
  private LocalDate checkInDate;

  @Column(name = "check_out_date", nullable = false)
  private LocalDate checkOutDate;

  @Column(name = "nightly_rate", nullable = false)
  private int nightlyRate;

  @Column(name = "room_charge", nullable = false)
  private int roomCharge;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private BookingStatus status = BookingStatus.BOOKED;

  @Column(name = "change_count", nullable = false)
  private int changeCount = 0;

  @Column(name = "change_fee", nullable = false)
  private int changeFee = 0;

  @Column(name = "cancel_fee", nullable = false)
  private int cancelFee = 0;

  @Column(name = "refund_amount", nullable = false)
  private int refundAmount = 0;

  @Column(name = "cancelled_date")
  private LocalDate cancelledDate;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }

  public Room getRoom() { return room; }
  public void setRoom(Room room) { this.room = room; }

  public String getGuestName() { return guestName; }
  public void setGuestName(String guestName) { this.guestName = guestName; }

  public LocalDate getCheckInDate() { return checkInDate; }
  public void setCheckInDate(LocalDate checkInDate) { this.checkInDate = checkInDate; }

  public LocalDate getCheckOutDate() { return checkOutDate; }
  public void setCheckOutDate(LocalDate checkOutDate) { this.checkOutDate = checkOutDate; }

  public int getNightlyRate() { return nightlyRate; }
  public void setNightlyRate(int nightlyRate) { this.nightlyRate = nightlyRate; }

  public int getRoomCharge() { return roomCharge; }
  public void setRoomCharge(int roomCharge) { this.roomCharge = roomCharge; }

  public BookingStatus getStatus() { return status; }
  public void setStatus(BookingStatus status) { this.status = status; }

  public int getChangeCount() { return changeCount; }
  public void setChangeCount(int changeCount) { this.changeCount = changeCount; }

  public int getChangeFee() { return changeFee; }
  public void setChangeFee(int changeFee) { this.changeFee = changeFee; }

  public int getCancelFee() { return cancelFee; }
  public void setCancelFee(int cancelFee) { this.cancelFee = cancelFee; }

  public int getRefundAmount() { return refundAmount; }
  public void setRefundAmount(int refundAmount) { this.refundAmount = refundAmount; }

  public LocalDate getCancelledDate() { return cancelledDate; }
  public void setCancelledDate(LocalDate cancelledDate) { this.cancelledDate = cancelledDate; }
}
