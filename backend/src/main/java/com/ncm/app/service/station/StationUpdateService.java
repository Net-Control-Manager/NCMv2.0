package com.ncm.app.service.station;

import com.ncm.app.dao.station.StationRepository;
import com.ncm.app.dto.location.GeocodingFailure;
import com.ncm.app.dto.location.GeocodingResult;
import com.ncm.app.dto.location.LocationDto;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.license.License;
import com.ncm.app.model.station.Station;
import com.ncm.app.service.geocoding.GeocodingService;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Copies a changed license to its Station (spec A2.4 AC17, AC20, AC21). */
@Service
@RequiredArgsConstructor
class StationUpdateService {

  private static final String ONLY_PO_BOX = "The new address has only a PO box.";
  private static final String INCOMPLETE =
      "A part of the new location wasn't found, such as the what3words address.";

  private final StationRepository stationRepository;
  private final LicenseAddressService licenseAddressService;
  private final GeocodingService geocodingService;
  private final StationRecordService stationRecordService;

  /**
   * Changes nothing if a changed address has no usable location, because a location is never
   * emptied. Asks the geocoding services only about a changed address or a missing location.
   *
   * @return why the change was aborted, or why the Station still has no location
   */
  Optional<String> updateStation(License license) {
    Station station =
        stationRepository
            .findById(license.fccId())
            .orElseThrow(() -> new NotFoundException("This Station doesn't exist."));
    boolean isNewAddress = !license.addressHash().equals(station.getAddressHash());
    if (license.street() == null && isNewAddress && station.hasLocation()) {
      return Optional.of(ONLY_PO_BOX);
    }
    if (license.street() != null && (isNewAddress || isLocationIncomplete(station))) {
      return updateWithLocation(station, license, isNewAddress);
    }
    updateDetailsIfChanged(station, license);
    return Optional.empty();
  }

  private Optional<String> updateWithLocation(
      Station station, License license, boolean isNewAddress) {
    GeocodingResult result = licenseAddressService.findLocation(license);
    Optional<String> problem = findProblem(station, result, isNewAddress);
    if (problem.isEmpty()) {
      stationRecordService.updateDetailsAndLocation(license, result.location());
      return problem;
    }
    if (isNewAddress) {
      return problem;
    }
    updateDetailsIfChanged(station, license);
    return problem.filter(reason -> !station.hasLocation());
  }

  private void updateDetailsIfChanged(Station station, License license) {
    if (!license.detailsHash().equals(station.getLicenseHash())) {
      stationRecordService.updateDetails(license);
    }
  }

  /** Without a what3words key, looking up a known place again would find nothing new (AC17). */
  private boolean isLocationIncomplete(Station station) {
    return !station.hasLocation()
        || (station.getWhat3words() == null && geocodingService.hasWhat3WordsKey());
  }

  /** A new address may have no county (AC20), but an unchanged one never loses it. */
  private static Optional<String> findProblem(
      Station station, GeocodingResult result, boolean isNewAddress) {
    if (!result.hasCoordinates()) {
      return Optional.of(reasonOf(result.failures().getFirst()));
    }
    LocationDto location = result.location();
    boolean isAnythingLost =
        (!isNewAddress && isLost(station.getCounty(), location.county()))
            || isLost(station.getGridSquare(), location.gridSquare())
            || isLost(station.getWhat3words(), location.what3words());
    return isAnythingLost ? Optional.of(INCOMPLETE) : Optional.empty();
  }

  private static boolean isLost(String current, String next) {
    return current != null && next == null;
  }

  private static String reasonOf(GeocodingFailure failure) {
    return switch (failure.reason()) {
      case NOT_FOUND -> "The address wasn't found.";
      case SERVICE_UNAVAILABLE -> "The address service didn't answer, or refused the request.";
      case KEY_MISSING -> "The key of the address service is missing.";
    };
  }
}
