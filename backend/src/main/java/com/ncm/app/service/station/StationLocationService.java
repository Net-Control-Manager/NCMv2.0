package com.ncm.app.service.station;

import com.ncm.app.config.MapSettings;
import com.ncm.app.dao.station.StationRepository;
import com.ncm.app.dto.location.GeocodingFailureReason;
import com.ncm.app.dto.location.GeocodingResult;
import com.ncm.app.dto.location.LocationDto;
import com.ncm.app.dto.station.ResetStationLocationRequest;
import com.ncm.app.dto.station.StationLocationResponse;
import com.ncm.app.dto.station.TypeStationLocationRequest;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.ExternalServiceException;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.license.License;
import com.ncm.app.model.station.Station;
import com.ncm.app.service.geocoding.LocationRouter;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lets Admins see and correct where a Station is (spec A2.7 AC15 to AC17). The lookups can take
 * many seconds, so they come before the transaction that saves the location. If one fails, nothing
 * changes.
 */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.NEVER)
public class StationLocationService {

  private final StationRepository stationRepository;
  private final StationLicenseService stationLicenseService;
  private final LicenseAddressService licenseAddressService;
  private final LocationRouter locationRouter;
  private final StationRecordService stationRecordService;
  private final StationMapper stationMapper;
  private final MapSettings mapSettings;

  /** AC17. */
  @PreAuthorize("@accessRules.admin()")
  @Transactional(readOnly = true)
  public StationLocationResponse getLocation(long stationId) {
    return stationRepository
        .findById(stationId)
        .map(station -> stationMapper.toLocation(station, mapSettings.tileUrl()))
        .orElseThrow(() -> new NotFoundException("This Station doesn't exist."));
  }

  /** AC15. */
  @PreAuthorize("@accessRules.adminWithRecentCode()")
  public void resetLocation(long stationId, ResetStationLocationRequest request) {
    Station station = requireActiveStation(stationId, request.version());
    License license =
        stationLicenseService
            .findLicenseOf(station)
            .orElseThrow(() ->
                new BusinessRuleException(
                    "NO_ACTIVE_LICENSE", "NCM has no usable license of this Station."));
    if (license.street() == null) {
      throw new BusinessRuleException(
          "LICENSE_WITHOUT_STREET", "The license has no street address, so it has no location.");
    }
    LocationDto location = requireFound(licenseAddressService.findLocation(license));
    stationRecordService.resetLocation(license, location, request.version());
  }

  /** AC16. Also accepts the license's current address, so the weekly update keeps the location. */
  @PreAuthorize("@accessRules.adminWithRecentCode()")
  public void typeLocation(long stationId, TypeStationLocationRequest request) {
    Station station = requireActiveStation(stationId, request.version());
    LocationDto location = requireFound(locationRouter.convertLocation(request.location()));
    Optional<License> license = stationLicenseService.findLicenseOf(station);
    stationRecordService.typeLocation(stationId, license, location, request.version());
  }

  /** Before the lookup, so nobody waits for one whose result can't be saved. */
  private Station requireActiveStation(long stationId, long version) {
    Station station =
        stationRepository
            .findById(stationId)
            .filter(found -> !found.isDeactivated())
            .orElseThrow(() -> new NotFoundException("There is no active Station with this ID."));
    StationVersions.requireUnchanged(station, version);
    return station;
  }

  /** A location without, for example, its what3words address is still useful. */
  private static LocationDto requireFound(GeocodingResult result) {
    if (result.hasCoordinates()) {
      return result.location();
    }
    GeocodingFailureReason reason = result.failures().getFirst().reason();
    if (reason == GeocodingFailureReason.NOT_FOUND) {
      throw new BusinessRuleException(
          "LOCATION_NOT_FOUND", "This location wasn't found. Nothing was changed.");
    }
    throw new ExternalServiceException(
        "LOCATION_SERVICE_FAILED", reason.getDescription() + " Nothing was changed.");
  }
}
