package com.ncm.app.service.station;

import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dao.account.UserAccountRepository;
import com.ncm.app.dao.station.StationRepository;
import com.ncm.app.dto.station.ChangeStationDetailsRequest;
import com.ncm.app.dto.station.StationDetailsResponse;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.ImpersonatedChange;
import com.ncm.app.model.station.Station;
import com.ncm.app.service.adminaction.AdminActionService;
import com.ncm.app.util.EmailAddresses;
import com.ncm.app.util.PhoneNumbers;
import com.ncm.app.util.Texts;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The names, contact details and credentials of the User's own Stations (spec A2.6 AC5 to AC8). */
@Service
@RequiredArgsConstructor
public class StationDetailsService {

  private final UserAccountRepository userAccountRepository;
  private final StationRepository stationRepository;
  private final StationMapper stationMapper;
  private final AdminActionService adminActionService;

  @PreAuthorize("@accessRules.user()")
  @Transactional(readOnly = true)
  public StationDetailsResponse getDetails(long stationId) {
    requireOwner(stationId);
    return stationRepository
        .findById(stationId)
        .map(stationMapper::toDetails)
        .orElseThrow(StationDetailsService::stationNotFound);
  }

  /**
   * Locks the Station before checking who has it, like a release, so that nothing is saved on a
   * Station that was released at the same moment.
   */
  @PreAuthorize("@accessRules.user()")
  @Transactional
  public StationDetailsResponse changeDetails(long stationId, ChangeStationDetailsRequest request) {
    Station station =
        stationRepository
            .lockStation(stationId)
            .orElseThrow(StationDetailsService::stationNotFound);
    requireOwner(stationId);
    StationVersions.requireUnchanged(station, request.version());
    String email = Texts.stripToNull(request.email());
    station.changeNames(request.changedFirstName(), request.changedLastName());
    station.setDistrict(Texts.stripToNull(request.district()));
    station.setEmail(email == null ? null : EmailAddresses.normalize(email));
    station.setPhoneNumber(PhoneNumbers.normalize(request.phoneNumber()));
    station.setCredentials(Texts.stripToNull(request.credentials()));
    adminActionService.recordIfImpersonated(ImpersonatedChange.STATION_DETAILS, stationId);
    return stationMapper.toDetails(stationRepository.saveAndFlush(station));
  }

  /** AC5: the same answer for a Station of someone else and for one that doesn't exist. */
  private void requireOwner(long stationId) {
    userAccountRepository
        .findById(AccountSessions.requireCurrentAccount().id())
        .filter(user -> user.getStationIds().contains(stationId))
        .orElseThrow(StationDetailsService::stationNotFound);
  }

  private static NotFoundException stationNotFound() {
    return new NotFoundException("You have no such Station.");
  }
}
