package com.ncm.app.service.station;

import com.ncm.app.dao.station.StationRepository;
import com.ncm.app.dto.location.LocationDto;
import com.ncm.app.dto.station.StationResponse;
import com.ncm.app.exception.ConflictException;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.AdminActionKind;
import com.ncm.app.model.license.License;
import com.ncm.app.model.station.Station;
import com.ncm.app.service.adminaction.AdminActionService;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Saves Stations, each in one short transaction. Whoever calls it looks up locations first. Locks a
 * Station before changing it or ending its sign-ins, as a claim does, so that the two can't block
 * each other for good (spec A3.1 AC8).
 */
@Service
@RequiredArgsConstructor
class StationRecordService {

  private final StationRepository stationRepository;
  private final StationLicenseService stationLicenseService;
  private final StationTokenService stationTokenService;
  private final StationMapper stationMapper;
  private final AdminActionService adminActionService;

  /**
   * AC14, AC18: the active Station with the license's callsign, unless it belongs to an earlier
   * holder. If the license's own Station was deactivated, it becomes active again. Empty if the
   * license has no Station yet. An earlier holder is older, so it is locked first.
   */
  @Transactional
  Optional<StationResponse> findOrActivateStation(License license) {
    stationRepository.lockCallsign(license.callsign());
    Optional<Station> holder = stationRepository.lockActiveByCallsign(license.callsign());
    if (holder.filter(station -> station.getId() >= license.fccId()).isPresent()) {
      return holder.map(stationMapper::toResponse);
    }
    Optional<Station> own = stationRepository.lockStation(license.fccId());
    own.ifPresent(station -> {
      requireNotReplaced(station);
      holder.ifPresent(this::deactivate);
      activate(station, license.callsign());
    });
    return own.map(stationMapper::toResponse);
  }

  /**
   * AC13, AC14: also deactivates the Station of an earlier holder. If someone else created this
   * Station in the meantime, that one is returned. Reads the license again, because looking up the
   * location takes time, and an import may have ended the license meanwhile.
   *
   * @param location may be unknown (AC16)
   */
  @Transactional
  StationResponse createStation(License license, LocationDto location) {
    stationLicenseService.requireSameHolder(license);
    return findOrActivateStation(license)
        .orElseGet(() -> {
          stationRepository.findActiveByCallsign(license.callsign()).ifPresent(this::deactivate);
          Station station = new Station(license);
          changeLocation(station, location);
          if (license.street() != null && !station.hasLocation()) {
            station.requestLocationNotice();
          }
          return stationMapper.toResponse(stationRepository.save(station));
        });
  }

  /** AC18: also signs everyone out who is signed in as this Station, but not its new holder. */
  @Transactional
  void deactivateStation(long id) {
    deactivate(lockStation(id));
  }

  /** AC17: for a license whose address didn't change, or has no location. */
  @Transactional
  void updateDetails(License license) {
    lockStation(license.fccId()).copyDetails(license);
  }

  /** AC17. An Admin may have typed a location during the lookup: that one stays. */
  @Transactional
  void updateDetailsAndLocation(License license, LocationDto location) {
    Station station = lockStation(license.fccId());
    if (!station.keepsTypedLocation(license)) {
      changeLocation(station, location);
    }
    station.copyDetails(license);
  }

  /**
   * Spec A2.7 AC15.
   *
   * @param version of the Station that the Admin saw
   */
  @Transactional
  void resetLocation(License license, LocationDto location, long version) {
    Station station = lockUnchangedStation(license.fccId(), version);
    station.copyDetails(license);
    changeLocation(station, location);
    recordAction(AdminActionKind.STATION_LOCATION_RESET, station);
  }

  /**
   * Spec A2.7 AC16.
   *
   * @param license the Station's own, if NCM has it
   * @param version of the Station that the Admin saw
   */
  @Transactional
  void typeLocation(long id, Optional<License> license, LocationDto location, long version) {
    Station station = lockUnchangedStation(id, version);
    license.ifPresent(station::copyDetails);
    station.typeLocation(
        location.latLong(), location.county(), location.gridSquare(), location.what3words());
    recordAction(AdminActionKind.STATION_LOCATION_TYPED, station);
  }

  /** AC23: these Stations won't be in the next daily email. */
  @Transactional
  void clearLocationNotices(List<Long> ids) {
    stationRepository.lockStations(ids);
    stationRepository.clearLocationNotices(ids);
  }

  private Station lockUnchangedStation(long id, long version) {
    Station station =
        stationRepository
            .lockActiveStation(id)
            .orElseThrow(() -> new NotFoundException("There is no active Station with this ID."));
    StationVersions.requireUnchanged(station, version);
    return station;
  }

  /** Without the location. */
  private void recordAction(AdminActionKind kind, Station station) {
    adminActionService.recordAction(kind, String.valueOf(station.getId()));
  }

  private Station lockStation(long id) {
    return stationRepository
        .lockStation(id)
        .orElseThrow(() -> new NotFoundException("This Station doesn't exist."));
  }

  /** Spec A2.6 AC3: it was replaced after the caller had looked for the license. */
  private static void requireNotReplaced(Station station) {
    if (station.isReplaced()) {
      throw new ConflictException("This callsign has just been replaced. Please try again.");
    }
  }

  /** AC18. Writes at once, because the database allows only one active Station per callsign. */
  private void deactivate(Station station) {
    station.deactivate();
    stationTokenService.endAll(station.getId());
    stationRepository.flush();
  }

  /** Nobody stays signed in with a callsign that this Station no longer has. */
  private void activate(Station station, String callsign) {
    if (!station.getCallsign().equals(callsign)) {
      stationTokenService.endAll(station.getId());
    }
    station.activate(callsign);
  }

  private static void changeLocation(Station station, LocationDto location) {
    station.changeLocation(
        location.latLong(), location.county(), location.gridSquare(), location.what3words());
  }
}
