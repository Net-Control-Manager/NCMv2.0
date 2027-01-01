package com.ncm.app.service.station;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.account.UserAccountRepository;
import com.ncm.app.dao.license.StationLicenseRepository;
import com.ncm.app.dao.station.StationRepository;
import com.ncm.app.dto.station.ClaimedStationResponse;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.ConflictException;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.ImpersonatedChange;
import com.ncm.app.model.account.UserAccount;
import com.ncm.app.model.station.Station;
import com.ncm.app.service.adminaction.AdminActionService;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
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
  private final StationLicenseRepository stationLicenseRepository;
  private final StationTokenService stationTokenService;
  private final StationMapper stationMapper;
  private final AdminActionService adminActionService;

  @Transactional(readOnly = true)
  List<ClaimedStationResponse> findStations(AccountName account) {
    return stationRepository.findAllById(findUser(account).getStationIds()).stream()
        .sorted(Comparator.comparing(Station::getLicenseType))
        .map(stationMapper::toClaimedStation)
        .toList();
  }

  /** For Admins, who see the Stations of many Users at once. Leaves out unknown IDs. */
  @Transactional(readOnly = true)
  public List<ClaimedStationResponse> findStations(Collection<Long> stationIds) {
    return stationRepository.findAllById(stationIds).stream()
        .map(stationMapper::toClaimedStation)
        .toList();
  }

  /**
   * AC1, AC5, AC6. Locks the Station first, like a sign-in with its callsign, so that none can
   * survive the claim and two Users can't both get it. A Station that it replaces (spec A2.6 AC1)
   * is older and locked before it, so two claims always lock in the same order.
   */
  @Transactional
  ClaimedStationResponse linkStation(AccountName account, long stationId) {
    Optional<Station> replaced = lockReplacedStation(stationId);
    Station station =
        stationRepository
            .lockActiveStation(stationId)
            .orElseThrow(
                () -> new ConflictException("This Station has just ended. Please try again."));
    UserAccount user = findUser(account);
    if (!user.getStationIds().contains(stationId)) {
      requireUnclaimed(stationId);
      replaced.ifPresent(old -> replaceStation(user, old, station));
      requireNoneOfThisKind(user, station);
      user.claimStation(station.getLicenseType(), stationId);
      stationTokenService.endAll(stationId);
      adminActionService.recordIfImpersonated(ImpersonatedChange.STATION_CLAIMED, stationId);
    }
    return stationMapper.toClaimedStation(station);
  }

  /**
   * AC7. Returns the callsign. Locks the Station before reading who has it, like a change of its
   * details, so that details saved at the same moment can't stay on it.
   */
  @Transactional
  public String releaseStation(AccountName account, long stationId) {
    Station station =
        stationRepository.lockStation(stationId).orElseThrow(ClaimRecordService::stationNotFound);
    UserAccount user = findUser(account);
    if (!user.getStationIds().contains(stationId)) {
      throw stationNotFound();
    }
    adminActionService.recordIfImpersonated(ImpersonatedChange.STATION_RELEASED, stationId);
    release(user, station);
    return station.getCallsign();
  }

  /** AC7: for an account that is being deleted. Locks its Stations before changing anything. */
  @Transactional
  public void releaseAllStations(AccountName account) {
    UserAccount user = findUser(account);
    stationRepository.lockStations(user.getStationIds()).forEach(station -> release(user, station));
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
    adminActionService.recordIfImpersonated(ImpersonatedChange.STATION_CHOSEN, stationId);
  }

  /**
   * Spec A2.7 AC14: for an Admin who knows that both belong to the same licensee. Locks the older
   * one first, like a claim. A User who still has the old Station keeps it, and nothing is linked.
   *
   * @param version of the current Station that the Admin saw
   */
  @Transactional
  void linkPreviousStation(long previousId, long stationId, long version) {
    Station previous = stationRepository.lockStation(previousId).orElseThrow();
    Station station =
        stationRepository
            .lockActiveStation(stationId)
            .orElseThrow(() -> new NotFoundException("There is no active Station with this ID."));
    StationVersions.requireUnchanged(station, version);
    if (previous.isReplaced()) {
      throw new ConflictException("The previous Station has just been replaced.");
    }
    replaceUnclaimedStation(previous, station);
  }

  private Optional<Station> lockReplacedStation(long stationId) {
    return stationLicenseRepository
        .findIdOfReplacedStation(stationId)
        .flatMap(stationRepository::lockStation)
        .filter(station -> !station.isReplaced());
  }

  /** Spec A2.6 AC1, AC4: only the details of the User's own Station move to the new one. */
  private void replaceStation(UserAccount user, Station old, Station station) {
    if (user.getStationIds().contains(old.getId())) {
      station.takeUserDetailsFrom(old);
      user.releaseStation(old.getId());
    }
    replaceUnclaimedStation(old, station);
  }

  private void replaceUnclaimedStation(Station old, Station station) {
    requireReplaceable(old.getId());
    old.replaceBy(station);
    stationTokenService.endAll(old.getId());
  }

  private void requireReplaceable(long stationId) {
    if (userAccountRepository.isClaimed(stationId)) {
      throw new ConflictException(
          "PREVIOUS_STATION_CLAIMED",
          "The Station with the previous callsign belongs to another account.");
    }
  }

  private static void release(UserAccount user, Station station) {
    user.releaseStation(station.getId());
    station.eraseUserDetails();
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
    return new NotFoundException("This account has no such Station.");
  }
}
