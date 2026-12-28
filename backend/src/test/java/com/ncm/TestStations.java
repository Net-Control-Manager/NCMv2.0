package com.ncm;

import com.ncm.app.service.station.StationTokenService;
import jakarta.servlet.http.Cookie;
import lombok.RequiredArgsConstructor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** Signs a test browser in with a callsign. No endpoint does that yet (spec A2.2 §3.4). */
@Component
@RequiredArgsConstructor
public class TestStations {

  public static final String STATION_COOKIE = "__Host-NCM-STATION";

  private final StationTokenService stationTokenService;

  /**
   * Returns the station cookie, to send with later requests.
   *
   * @param cookies what the browser already has
   */
  public Cookie signIn(String callsign, Cookie... cookies) {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setCookies(cookies);
    MockHttpServletResponse response = new MockHttpServletResponse();
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request, response));
    try {
      stationTokenService.signIn(callsign);
    } finally {
      RequestContextHolder.resetRequestAttributes();
    }
    return response.getCookie(STATION_COOKIE);
  }
}
