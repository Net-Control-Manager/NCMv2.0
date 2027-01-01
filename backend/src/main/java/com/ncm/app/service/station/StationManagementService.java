package com.ncm.app.service.station;

import com.ncm.app.dao.station.StationListRepository;
import com.ncm.app.dao.station.StationRepository;
import com.ncm.app.dto.station.ChangeStationNamesRequest;
import com.ncm.app.dto.station.EnterPreviousCallsignRequest;
import com.ncm.app.dto.station.ListedStationResponse;
import com.ncm.app.dto.station.StationSearchRequest;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.AdminActionKind;
import com.ncm.app.model.station.Station;
import com.ncm.app.model.station.TemporaryStation;
import com.ncm.app.service.SortRules;
import com.ncm.app.service.adminaction.AdminActionService;
import com.ncm.app.util.Callsigns;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** How Admins find Stations and change their names and callsign history (spec A2.7 AC14). */
@Service
@RequiredArgsConstructor
public class StationManagementService {

  private static final Map<String, String> SORT_COLUMNS =
      Map.of(
          "callsign", "callsign",
          "firstName", "first_name",
          "lastName", "last_name");

  private final StationListRepository stationListRepository;
  private final StationRepository stationRepository;
  private final ClaimRecordService claimRecordService;
  private final StationMapper stationMapper;
  private final AdminActionService adminActionService;

  @PreAuthorize("@accessRules.admin()")
  @Transactional(readOnly = true)
  public Page<ListedStationResponse> searchStations(
      StationSearchRequest request, Pageable pageable) {
    return stationListRepository
        .search(
            stationMapper.toFilter(request),
            Instant.now().minus(TemporaryStation.LIFETIME),
            SortRules.sortedPageOfColumns(pageable, SORT_COLUMNS, "id"))
        .map(stationMapper::toListedStation);
  }

  @PreAuthorize("@accessRules.adminWithRecentCode()")
  @Transactional
  public void changeNames(long stationId, ChangeStationNamesRequest request) {
    Station station =
        stationRepository
            .lockStation(stationId)
            .orElseThrow(() -> new NotFoundException("This Station doesn't exist."));
    StationVersions.requireUnchanged(station, request.version());
    station.changeNames(request.changedFirstName(), request.changedLastName());
    adminActionService.recordAction(
        AdminActionKind.STATION_NAMES_CHANGED, String.valueOf(stationId));
  }

  /** For a new callsign that the FCC's data doesn't connect with the old one (A2.6 AC2 to AC4). */
  @PreAuthorize("@accessRules.adminWithRecentCode()")
  @Transactional
  public void enterPreviousCallsign(long stationId, EnterPreviousCallsignRequest request) {
    long previousId = findPreviousStation(stationId, Callsigns.normalize(request.callsign()));
    claimRecordService.linkPreviousStation(previousId, stationId, request.version());
    adminActionService.recordAction(
        AdminActionKind.STATION_PREVIOUS_CALLSIGN_ENTERED,
        String.valueOf(stationId),
        "Replaced Station: " + previousId);
  }

  /** The same licensee's Station first. Never guesses between Stations of others. */
  private long findPreviousStation(long stationId, String callsign) {
    List<Long> sameLicensee = stationRepository.findOlderOfSameLicensee(stationId, callsign);
    if (!sameLicensee.isEmpty()) {
      return sameLicensee.getFirst();
    }
    List<Long> all = stationRepository.findOlderHamStations(stationId, callsign);
    if (all.isEmpty()) {
      throw new BusinessRuleException(
          "PREVIOUS_STATION_UNKNOWN",
          "NCM has no older ham Station with this callsign that could be linked.");
    }
    if (all.size() > 1) {
      throw new BusinessRuleException(
          "PREVIOUS_STATION_UNCLEAR",
          "Several licensees had this callsign, and none has this Station's registration number.");
    }
    return all.getFirst();
  }
}
