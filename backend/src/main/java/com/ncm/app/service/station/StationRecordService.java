package com.ncm.app.service.station;

import com.ncm.app.dao.station.StationRepository;
import com.ncm.app.dto.location.LocationDto;
import com.ncm.app.dto.station.StationResponse;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.license.License;
import com.ncm.app.model.station.Station;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Saves Stations, each in one short transaction. Whoever calls it looks up locations first. */
@Service
@RequiredArgsConstructor
class StationRecordService {

  private final StationRepository stationRepository;
  private final StationLicenseService stationLicenseService;
  private final StationTokenService stationTokenService;
  private final StationMapper stationMapper;

  /**
   * AC14, AC18: the active Station with the license's callsign, unless it belongs to an earlier
   * holder. If the license's own Station was deactivated, it becomes active again. Empty if the
   * license has no Station yet.
   */
  @Transactional
  Optional<StationResponse> findOrActivateStation(License license) {
    stationRepository.lockCallsign(license.callsign());
    Optional<Station> holder = stationRepository.findActiveByCallsign(license.callsign());
    if (holder.filter(station -> station.getId() >= license.fccId()).isPresent()) {
      return holder.map(stationMapper::toResponse);
    }
    Optional<Station> own = stationRepository.findById(license.fccId());
    own.ifPresent(station -> {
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

  /**
   * AC18: also signs everyone out who used its callsign. Does nothing if the Station was
   * deactivated in the meantime, because its callsign may then have a new holder.
   */
  @Transactional
  void deactivateStation(long id) {
    Station station = requireStation(id);
    if (!station.isDeactivated()) {
      deactivate(station);
    }
  }

  /** AC17: for a license whose address didn't change, or has no location. */
  @Transactional
  void updateDetails(License license) {
    requireStation(license.fccId()).copyDetails(license);
  }

  /** AC17. */
  @Transactional
  void updateDetailsAndLocation(License license, LocationDto location) {
    Station station = requireStation(license.fccId());
    station.copyDetails(license);
    changeLocation(station, location);
  }

  /** AC23: these Stations won't be in the next daily email. */
  @Transactional
  void clearLocationNotices(List<Long> ids) {
    stationRepository.clearLocationNotices(ids);
  }

  private Station requireStation(long id) {
    return stationRepository
        .findById(id)
        .orElseThrow(() -> new NotFoundException("This Station doesn't exist."));
  }

  /** AC18. Writes at once, because the database allows only one active Station per callsign. */
  private void deactivate(Station station) {
    station.deactivate();
    stationTokenService.endAll(station.getCallsign());
    stationRepository.flush();
  }

  /**
   * Nobody stays signed in with a callsign that this Station no longer has. If it was deactivated,
   * those tokens ended then, and new ones belong to the callsign's new holder.
   */
  private void activate(Station station, String callsign) {
    if (!station.isDeactivated() && !station.getCallsign().equals(callsign)) {
      stationTokenService.endAll(station.getCallsign());
    }
    station.activate(callsign);
  }

  private static void changeLocation(Station station, LocationDto location) {
    station.changeLocation(
        location.latLong(), location.county(), location.gridSquare(), location.what3words());
  }
}
