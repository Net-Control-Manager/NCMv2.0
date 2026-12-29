package com.ncm.app.service.station;

import com.ncm.app.config.StationSettings;
import com.ncm.app.dao.station.StationRepository;
import com.ncm.app.dto.location.GeocodingResult;
import com.ncm.app.dto.location.LocationDto;
import com.ncm.app.dto.station.StationResponse;
import com.ncm.app.dto.systemstatus.SystemErrorKind;
import com.ncm.app.model.license.License;
import com.ncm.app.service.systemstatus.SystemErrorRecorder;
import com.ncm.app.util.Callsigns;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Creates the Station of an FCC license when it uses NCM for the first time (spec A2.4 §3.2). */
@Slf4j
@Service
@RequiredArgsConstructor
public class StationImportService {

  private static final Duration ONE_DAY = Duration.ofHours(24);

  private final StationLicenseService stationLicenseService;
  private final LicenseAddressService licenseAddressService;
  private final StationRecordService stationRecordService;
  private final StationRepository stationRepository;
  private final StationSettings stationSettings;
  private final SystemErrorRecorder systemErrorRecorder;

  /**
   * AC13 to AC16: returns the Station with this callsign, and creates it if needed. An old callsign
   * finds the Station that replaced its own (spec A2.6 AC3). Doesn't check who asks: the caller
   * does. Can take seconds, and is refused in a transaction, because it may look up the address.
   */
  @Transactional(propagation = Propagation.NEVER)
  public StationResponse importStation(String callsign) {
    String current = stationLicenseService.findCurrentCallsign(Callsigns.normalize(callsign));
    License license = stationLicenseService.requireLicense(current);
    return stationRecordService
        .findOrActivateStation(license)
        .orElseGet(() -> stationRecordService.createStation(license, findLocation(license)));
  }

  /** AC16: keeps whatever was found. */
  private LocationDto findLocation(License license) {
    if (license.street() == null || isLookupLimitReached()) {
      return LocationDto.UNKNOWN;
    }
    GeocodingResult result = licenseAddressService.findLocation(license);
    if (!result.hasCoordinates()) {
      String reason = result.failures().getFirst().reason().getDescription();
      systemErrorRecorder.recordError(
          SystemErrorKind.ADDRESS_LOOKUP_FAILED, license.callsign(), reason);
    }
    return result.location();
  }

  /**
   * Spec A2.5 AC16: nobody can use up the quota of the address services by signing in with many
   * callsigns. The weekly update finds the location later.
   */
  private boolean isLookupLimitReached() {
    long newStations = stationRepository.countByDateCreatedAfter(Instant.now().minus(ONE_DAY));
    boolean isReached = newStations >= stationSettings.lookupsPerDay();
    if (isReached) {
      log.warn("A new Station is created without an address lookup: {} in 24 hours", newStations);
    }
    return isReached;
  }
}
