package com.ncm;

import com.ncm.app.service.station.StationTokenService;
import jakarta.servlet.http.Cookie;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** Deletes Stations, and signs a test browser in with a callsign. No endpoint does that yet. */
@Component
@RequiredArgsConstructor
public class TestStations {

  public static final String STATION_COOKIE = "__Host-NCM-STATION";

  private final StationTokenService stationTokenService;
  private final JdbcTemplate jdbcTemplate;

  public void deleteAll() {
    jdbcTemplate.update("UPDATE user_account SET ham_station_id = null, gmrs_station_id = null");
    jdbcTemplate.update("DELETE FROM station");
  }

  public List<String> callsignsWithTokens() {
    return jdbcTemplate.queryForList("SELECT callsign FROM station_token", String.class);
  }

  public void signEveryoneOut() {
    jdbcTemplate.update("DELETE FROM station_token");
  }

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
