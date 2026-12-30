package com.ncm;

import static org.awaitility.Awaitility.await;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.station.StationRepository;
import com.ncm.app.model.license.LicenseType;
import com.ncm.app.model.station.Station;
import com.ncm.app.service.station.StationTokenService;
import com.ncm.app.service.station.TemporaryStationService;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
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
  private final TemporaryStationService temporaryStationService;
  private final StationRepository stationRepository;
  private final JdbcTemplate jdbcTemplate;

  public void deleteAll() {
    signEveryoneOut();
    jdbcTemplate.update("DELETE FROM temporary_station");
    jdbcTemplate.update("UPDATE user_account SET ham_station_id = null, gmrs_station_id = null");
    jdbcTemplate.update("DELETE FROM station");
  }

  public List<String> callsignsWithTokens() {
    return jdbcTemplate.queryForList(
        "SELECT callsign FROM station_token JOIN station ON station.id = station_id", String.class);
  }

  public void signEveryoneOut() {
    jdbcTemplate.update("DELETE FROM station_token");
  }

  /** An active amateur Station without a location or a license. */
  public long add(String callsign) {
    return add(callsign, LicenseType.AMATEUR);
  }

  public long add(String callsign, LicenseType type) {
    long id = ThreadLocalRandom.current().nextLong(1_000_000_000L, Long.MAX_VALUE);
    jdbcTemplate.update(
        """
        INSERT INTO station
          (id, callsign, license_type, country, date_created, license_hash, address_hash, version)
        VALUES (?, ?, ?, 'US', now(), '', '', 0)
        """,
        id,
        callsign,
        type.name());
    return id;
  }

  /**
   * Returns the station cookie, to send with later requests. Adds the Station if there is none.
   *
   * @param cookies what the browser already has
   */
  public Cookie signIn(String callsign, Cookie... cookies) {
    long id =
        stationRepository
            .findActiveByCallsign(callsign)
            .map(Station::getId)
            .orElseGet(() -> add(callsign));
    return inRequest(() -> stationTokenService.signIn(id), cookies);
  }

  public long stationId(String callsign) {
    return stationRepository.findActiveByCallsign(callsign).orElseThrow().getId();
  }

  /** Links the Station to the User as their ham or GMRS Station, depending on its license. */
  public void claim(AccountName user, long stationId) {
    jdbcTemplate.update(
        """
        UPDATE user_account SET
          ham_station_id = CASE license_type WHEN 'AMATEUR' THEN station.id ELSE ham_station_id END,
          gmrs_station_id = CASE license_type WHEN 'GMRS' THEN station.id ELSE gmrs_station_id END
        FROM station WHERE user_account.id = ? AND station.id = ?
        """,
        user.id(),
        stationId);
  }

  /** Until some request waits for a row that another transaction has locked. */
  public void awaitAWaitingLock() {
    awaitWaitingLocks(1);
  }

  /** Like {@link #awaitAWaitingLock}, for several requests. */
  public void awaitWaitingLocks(int number) {
    await()
        .until(() ->
            jdbcTemplate.queryForObject(
                    "SELECT count(*) FROM pg_stat_activity WHERE wait_event_type = 'Lock'",
                    Integer.class)
                >= number);
  }

  /** Like {@link #signIn}, for a temporary Station. */
  public Cookie signInTemporarily(String callsign, Cookie... cookies) {
    return inRequest(() -> temporaryStationService.signIn(callsign), cookies);
  }

  private static Cookie inRequest(Runnable signIn, Cookie... cookies) {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setCookies(cookies);
    MockHttpServletResponse response = new MockHttpServletResponse();
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request, response));
    try {
      signIn.run();
    } finally {
      RequestContextHolder.resetRequestAttributes();
    }
    return response.getCookie(STATION_COOKIE);
  }
}
