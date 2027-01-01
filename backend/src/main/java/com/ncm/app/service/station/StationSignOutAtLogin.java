package com.ncm.app.service.station;

import com.ncm.app.config.security.StationCookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.stereotype.Component;

/** One browser has one identity: logging in ends its callsign sign-in (spec A2.5 AC12). */
@Component
@RequiredArgsConstructor
class StationSignOutAtLogin implements SessionAuthenticationStrategy {

  private final StationTokenService stationTokenService;
  private final StationCookie stationCookie;

  @Override
  public void onAuthentication(
      Authentication authentication, HttpServletRequest request, HttpServletResponse response) {
    if (stationCookie.getToken().isPresent()) {
      stationTokenService.signOut();
    }
  }
}
