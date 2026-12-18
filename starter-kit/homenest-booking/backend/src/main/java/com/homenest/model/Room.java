package com.homenest.model;

import jakarta.persistence.*;

@Entity
@Table(name = "rooms")
public class Room {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 100)
  private String name;

  @Enumerated(EnumType.STRING)
  @Column(name = "room_type", nullable = false, length = 10)
  private RoomType roomType;

  @Column(name = "nightly_rate", nullable = false)
  private int nightlyRate;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }

  public String getName() { return name; }
  public void setName(String name) { this.name = name; }

  public RoomType getRoomType() { return roomType; }
  public void setRoomType(RoomType roomType) { this.roomType = roomType; }

  public int getNightlyRate() { return nightlyRate; }
  public void setNightlyRate(int nightlyRate) { this.nightlyRate = nightlyRate; }
}
