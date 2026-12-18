package com.homenest.dto;

public class CreateBookingRequest {
  private Long roomId;
  private String guestName;
  private String checkInDate;
  private String checkOutDate;

  public Long getRoomId() { return roomId; }
  public void setRoomId(Long roomId) { this.roomId = roomId; }

  public String getGuestName() { return guestName; }
  public void setGuestName(String guestName) { this.guestName = guestName; }

  public String getCheckInDate() { return checkInDate; }
  public void setCheckInDate(String checkInDate) { this.checkInDate = checkInDate; }

  public String getCheckOutDate() { return checkOutDate; }
  public void setCheckOutDate(String checkOutDate) { this.checkOutDate = checkOutDate; }
}
