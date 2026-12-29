package com.ncm.app.service.station;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dao.station.StationRepository;
import com.ncm.app.dto.station.CurrentStation;
import com.ncm.app.service.login.AccessRules;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The only place that decides which Station a request acts as (spec A2.5 AC9). Asks the database
 * each time, so a released claim, a revoked sign-in or a deactivated Station counts at once (AC11).
 */
@Service
@RequiredArgsConstructor
public class CurrentStationService {

  private final AccessRules accessRules;
  private final StationRepository stationRepository;
  private final StationTokenService stationTokenService;
  private final StationMapper stationMapper;

  /** Whoever is logged in never acts as the Station of the browser's callsign sign-in. */
  @Transactional(readOnly = true)
  public Optional<CurrentStation> findCurrentStation() {
    return AccountSessions.currentAccount()
        .map(this::findStationOf)
        .orElseGet(stationTokenService::findSignIn);
  }

  /** None for an Admin, and none for a User who still owes the second login step. */
  private Optional<CurrentStation> findStationOf(AccountName account) {
    if (!accessRules.isUser()) {
      return Optional.empty();
    }
    return stationRepository.findActiveStationsOfUser(account.id()).stream()
        .findFirst()
        .map(stationMapper::toCurrentStation);
  }
}
