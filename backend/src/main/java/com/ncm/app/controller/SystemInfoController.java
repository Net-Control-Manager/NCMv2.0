package com.ncm.app.controller;

import com.ncm.app.dto.SystemInfoResponse;
import com.ncm.app.service.SystemInfoService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system")
@RequiredArgsConstructor
class SystemInfoController {

  private final SystemInfoService systemInfoService;

  @GetMapping("/info")
  SystemInfoResponse getSystemInfo() {
    return systemInfoService.getSystemInfo();
  }
}
