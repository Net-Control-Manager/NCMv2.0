package com.ncm.app.service.station;

import com.ncm.app.dto.location.LocationDto;
import com.ncm.app.dto.station.StationResponse;
import com.ncm.app.model.license.License;
import com.ncm.app.util.Callsigns;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Creates the Station of an FCC license when it uses NCM for the first time (spec A2.4 §3.2). */
@Service
@RequiredArgsConstructor
public class StationImportService {

  private final StationLicenseService stationLicenseService;
  private final LicenseAddressService licenseAddressService;
  private final StationRecordService stationRecordService;

  /**
   * AC13 to AC16: returns the Station with this callsign, and creates it if needed. Doesn't check
   * who asks: the caller does. Can take seconds, and is refused in a transaction, because it may
   * look up the address.
   */
  @Transactional(propagation = Propagation.NEVER)
  public StationResponse importStation(String callsign) {
    License license = stationLicenseService.requireLicense(Callsigns.normalize(callsign));
    return stationRecordService
        .findOrActivateStation(license)
        .orElseGet(() -> stationRecordService.createStation(license, findLocation(license)));
  }

  /** AC16: keeps whatever was found. */
  private LocationDto findLocation(License license) {
    return license.street() == null
        ? LocationDto.UNKNOWN
        : licenseAddressService.findLocation(license).location();
  }
}
