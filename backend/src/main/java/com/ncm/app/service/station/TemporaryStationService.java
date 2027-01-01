package com.ncm.app.service.station;

import com.ncm.app.dao.station.StationTokenRepository;
import com.ncm.app.dao.station.TemporaryStationRepository;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.ConflictException;
import com.ncm.app.model.station.TemporaryStation;
import com.ncm.app.util.Callsigns;
import com.ncm.app.util.validators.TemporaryCallsignValidator;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Stations without an FCC license (spec A2.5 §3.4). */
@Service
@RequiredArgsConstructor
public class TemporaryStationService {

  private final TemporaryStationRepository temporaryStationRepository;
  private final StationTokenRepository stationTokenRepository;
  private final StationTokenService stationTokenService;

  /**
   * AC18, AC19: creates the Station and signs this browser in as it. First ends the browser's
   * earlier sign-in, so it can also start again with the same callsign.
   */
  @Transactional
  public void signIn(String callsign) {
    String normalized = Callsigns.normalize(callsign);
    if (!TemporaryCallsignValidator.isValid(normalized)) {
      throw new BusinessRuleException(
          "CALLSIGN_NOT_ALLOWED",
          "Use 3 to 20 letters, digits and hyphens, with at least one letter or digit, that don't"
              + " look like an FCC callsign.");
    }
    stationTokenService.endCurrentToken();
    endExpiredStations();
    UUID id = UUID.randomUUID();
    if (temporaryStationRepository.insertIfCallsignIsFree(id, normalized, Instant.now()) == 0) {
      throw new ConflictException("CALLSIGN_IN_USE", "Someone else is using this callsign now.");
    }
    stationTokenService.signInTemporarily(id);
  }

  /** AC20. Their tokens don't work anymore anyway; this also frees their callsigns. */
  @Transactional
  public void endExpiredStations() {
    Instant createdUntil = Instant.now().minus(TemporaryStation.LIFETIME);
    stationTokenRepository.deleteOfExpiredStations(createdUntil);
    temporaryStationRepository.markExpiredDeleted(createdUntil);
  }
}
