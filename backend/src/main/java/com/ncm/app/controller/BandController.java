package com.ncm.app.controller;

import com.ncm.app.dto.DefaultOrCustomEntryResponse;
import com.ncm.app.service.net.BandService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The Bands that the logged-in User can choose. */
@RestController
@RequestMapping("/api/v1/bands")
@RequiredArgsConstructor
class BandController {

  private final BandService bandService;

  @GetMapping
  List<DefaultOrCustomEntryResponse> getBands() {
    return bandService.findBands();
  }
}
