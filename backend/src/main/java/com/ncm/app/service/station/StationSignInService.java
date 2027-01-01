package com.ncm.app.service.station;

import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.station.StationResponse;
import com.ncm.app.exception.ConflictException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Lets visitors without an account take part with only a callsign (spec A2.5 §3.3, §3.4). Has no
 * transaction, because creating a Station may look up its address.
 */
@Service
@RequiredArgsConstructor
public class StationSignInService {

  private final StationImportService stationImportService;
  private final StationTokenService stationTokenService;
  private final TemporaryStationService temporaryStationService;

  /** AC14, AC15: with an FCC callsign. Its Station is created if needed. */
  public void signIn(String callsign) {
    requireNotLoggedIn();
    StationResponse station = stationImportService.importStation(callsign);
    stationTokenService.signIn(station.id());
  }

  /** AC18: with a callsign of the visitor's own choice. */
  public void signInTemporarily(String callsign) {
    requireNotLoggedIn();
    temporaryStationService.signIn(callsign);
  }

  /** AC12: one browser has one identity. */
  private static void requireNotLoggedIn() {
    if (AccountSessions.currentAccount().isPresent()) {
      throw new ConflictException("ALREADY_LOGGED_IN", "Log out first to sign in with a callsign.");
    }
  }
}
