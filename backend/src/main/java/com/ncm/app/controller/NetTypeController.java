package com.ncm.app.controller;

import com.ncm.app.dto.DefaultOrCustomEntryResponse;
import com.ncm.app.service.net.NetTypeService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The Net Types that the logged-in User can choose. */
@RestController
@RequestMapping("/api/v1/net-types")
@RequiredArgsConstructor
class NetTypeController {

  private final NetTypeService netTypeService;

  @GetMapping
  List<DefaultOrCustomEntryResponse> getNetTypes() {
    return netTypeService.findNetTypes();
  }
}
