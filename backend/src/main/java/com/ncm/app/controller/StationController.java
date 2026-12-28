package com.ncm.app.controller;

import com.ncm.app.service.station.StationTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** A browser that is signed in with a callsign (spec A2.2 §3.4). */
@RestController
@RequestMapping("/api/v1/station")
@RequiredArgsConstructor
class StationController {

  private final StationTokenService stationTokenService;

  /** Public: it only ends the token that the browser itself sends. */
  @PostMapping("/sign-out")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void signOutStation() {
    stationTokenService.signOut();
  }
}
