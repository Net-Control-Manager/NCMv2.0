package com.ncm.app.controller;

import com.ncm.app.dto.DashboardResponse;
import com.ncm.app.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The first page of the admin portal. */
@RestController
@RequestMapping("/api/v1/admin/dashboard")
@RequiredArgsConstructor
class DashboardController {

  private final DashboardService dashboardService;

  @GetMapping
  DashboardResponse getDashboard() {
    return dashboardService.getDashboard();
  }
}
