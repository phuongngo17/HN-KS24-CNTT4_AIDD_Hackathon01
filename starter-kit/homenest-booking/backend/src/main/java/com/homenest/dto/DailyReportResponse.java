package com.homenest.dto;

public class DailyReportResponse {
  private final String date;
  private final int totalRooms;
  private final int occupiedRooms;
  private final int occupancyRate;
  private final int roomRevenue;
  private final int changeFeeRevenue;
  private final int cancelFeeRevenue;
  private final int totalRevenue;
  private final int checkInCount;
  private final int checkOutCount;
  private final int cancelledCount;

  public DailyReportResponse(
      String date,
      int totalRooms,
      int occupiedRooms,
      int occupancyRate,
      int roomRevenue,
      int changeFeeRevenue,
      int cancelFeeRevenue,
      int totalRevenue,
      int checkInCount,
      int checkOutCount,
      int cancelledCount) {
    this.date = date;
    this.totalRooms = totalRooms;
    this.occupiedRooms = occupiedRooms;
    this.occupancyRate = occupancyRate;
    this.roomRevenue = roomRevenue;
    this.changeFeeRevenue = changeFeeRevenue;
    this.cancelFeeRevenue = cancelFeeRevenue;
    this.totalRevenue = totalRevenue;
    this.checkInCount = checkInCount;
    this.checkOutCount = checkOutCount;
    this.cancelledCount = cancelledCount;
  }

  public String getDate() { return date; }
  public int getTotalRooms() { return totalRooms; }
  public int getOccupiedRooms() { return occupiedRooms; }
  public int getOccupancyRate() { return occupancyRate; }
  public int getRoomRevenue() { return roomRevenue; }
  public int getChangeFeeRevenue() { return changeFeeRevenue; }
  public int getCancelFeeRevenue() { return cancelFeeRevenue; }
  public int getTotalRevenue() { return totalRevenue; }
  public int getCheckInCount() { return checkInCount; }
  public int getCheckOutCount() { return checkOutCount; }
  public int getCancelledCount() { return cancelledCount; }
}
