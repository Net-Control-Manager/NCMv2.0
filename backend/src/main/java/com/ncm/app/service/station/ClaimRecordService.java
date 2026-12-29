package com.ncm.app.service.station;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.account.UserAccountRepository;
import com.ncm.app.dao.station.StationRepository;
import com.ncm.app.dto.station.ClaimedStationResponse;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.ConflictException;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.account.UserAccount;
import com.ncm.app.model.station.Station;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The stored links between Users and their Stations. Doesn't check who is calling: the services
 * that use it do.
 */
@Service
@RequiredArgsConstructor
public class ClaimRecordService {

  private final UserAccountRepository userAccountRepository;
  private final StationRepository stationRepository;
  private final StationTokenService stationTokenService;
  private final StationMapper stationMapper;

  @Transactional(readOnly = true)
  List<ClaimedStationResponse> findStations(AccountName account) {
    return stationRepository.findAllById(findUser(account).getStationIds()).stream()
        .sorted(Comparator.comparing(Station::getLicenseType))
        .map(stationMapper::toClaimedStation)
        .toList();
  }

  /**
   * AC1, AC5, AC6. Locks the Station first, like a sign-in with its callsign, so that none can
   * survive the claim and two Users can't both get it.
   */
  @Transactional
  ClaimedStationResponse linkStation(AccountName account, long stationId) {
    Station station =
        stationRepository
            .lockActiveStation(stationId)
            .orElseThrow(
                () -> new ConflictException("This Station has just ended. Please try again."));
    UserAccount user = findUser(account);
    if (!user.getStationIds().contains(stationId)) {
      requireUnclaimed(stationId);
      requireNoneOfThisKind(user, station);
      user.claimStation(station.getLicenseType(), stationId);
      stationTokenService.endAll(stationId);
    }
    return stationMapper.toClaimedStation(station);
  }

  /** AC7. */
  @Transactional
  void releaseStation(AccountName account, long stationId) {
    UserAccount user = findUser(account);
    if (!user.getStationIds().contains(stationId)) {
      throw stationNotFound();
    }
    release(user, stationId);
  }

  /** AC7: for an account that is being deleted. */
  @Transactional
  public void releaseAllStations(AccountName account) {
    UserAccount user = findUser(account);
    user.getStationIds().forEach(stationId -> release(user, stationId));
  }

  /** AC10. Only a Station that works now. */
  @Transactional
  void chooseStation(AccountName account, long stationId) {
    Station chosen =
        stationRepository.findActiveStationsOfUser(account.id()).stream()
            .filter(station -> station.getId() == stationId)
            .findFirst()
            .orElseThrow(ClaimRecordService::stationNotFound);
    findUser(account).chooseStation(chosen.getLicenseType());
  }

  private void release(UserAccount user, long stationId) {
    user.releaseStation(stationId);
    stationRepository.findById(stationId).orElseThrow().eraseUserDetails();
  }

  private void requireUnclaimed(long stationId) {
    if (userAccountRepository.isClaimed(stationId)) {
      throw new ConflictException("STATION_CLAIMED", "This Station belongs to another account.");
    }
  }

  private static void requireNoneOfThisKind(UserAccount user, Station station) {
    if (user.hasStation(station.getLicenseType())) {
      throw new BusinessRuleException(
          "STATION_KIND_TAKEN", "Release your current Station of this kind first.");
    }
  }

  /** Creating a Station takes time, and the account may have been deleted meanwhile. */
  private UserAccount findUser(AccountName account) {
    return userAccountRepository
        .findById(account.id())
        .filter(user -> !user.isDeleted())
        .orElseThrow(() -> new NotFoundException("This User account doesn't exist."));
  }

  private static NotFoundException stationNotFound() {
    return new NotFoundException("You have no such Station.");
  }
}
