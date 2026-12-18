package com.homenest.controller;

import com.homenest.dto.DailyReportResponse;
import com.homenest.service.BookingService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
  private final BookingService bookingService;

  public ReportController(BookingService bookingService) {
    this.bookingService = bookingService;
  }

  @GetMapping("/daily")
  public DailyReportResponse getDailyReport(@RequestParam(required = false) String date) {
    return bookingService.getDailyReport(date);
  }
}
