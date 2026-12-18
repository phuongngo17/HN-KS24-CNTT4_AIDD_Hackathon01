package com.homenest.controller;

import com.homenest.model.Room;
import com.homenest.service.BookingService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {
  private final BookingService bookingService;

  public RoomController(BookingService bookingService) {
    this.bookingService = bookingService;
  }

  @GetMapping
  public Map<String, List<Room>> listRooms() {
    return Map.of("rooms", bookingService.listRooms());
  }
}
