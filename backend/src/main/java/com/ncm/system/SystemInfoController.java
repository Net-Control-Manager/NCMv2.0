package com.ncm.system;

import com.ncm.system.dto.SystemInfoResponse;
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
