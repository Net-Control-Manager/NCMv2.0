package com.ncm.app.controller;

import com.ncm.app.dto.station.StationSignInRequest;
import com.ncm.app.service.station.StationSignInService;
import com.ncm.app.service.station.StationTokenService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** A browser that is signed in with a callsign (specs A2.2 §3.4 and A2.5). */
@RestController
@RequestMapping("/api/v1/station")
@RequiredArgsConstructor
class StationController {

  private final StationSignInService stationSignInService;
  private final StationTokenService stationTokenService;

  /**
   * Public: with an FCC callsign. The callsign is in the body, because nginx logs the address of
   * every request.
   */
  @PostMapping("/sign-in")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void signInStation(@Valid @RequestBody StationSignInRequest request) {
    stationSignInService.signIn(request.callsign());
  }

  /** Public: with a callsign of the visitor's own choice, for a temporary Station. */
  @PostMapping("/temporary-sign-in")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void signInTemporaryStation(@Valid @RequestBody StationSignInRequest request) {
    stationSignInService.signInTemporarily(request.callsign());
  }

  /** Public: it only ends the token that the browser itself sends. */
  @PostMapping("/sign-out")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void signOutStation() {
    stationTokenService.signOut();
  }
}
