package com.ncm.app.service.station;

import com.ncm.app.dao.license.StationLicenseRepository;
import com.ncm.app.dto.location.LocationDto;
import com.ncm.app.dto.station.StationResponse;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.model.license.License;
import com.ncm.app.model.license.LicenseType;
import com.ncm.app.util.Callsigns;
import java.util.Arrays;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Creates the Station of an FCC license when it uses NCM for the first time (spec A2.4 §3.2). */
@Service
@RequiredArgsConstructor
public class StationImportService {

  private final StationLicenseRepository stationLicenseRepository;
  private final LicenseAddressService licenseAddressService;
  private final StationRecordService stationRecordService;

  /**
   * AC13 to AC16: returns the Station with this callsign, and creates it if needed. Doesn't check
   * who asks: the caller does. Can take seconds, and is refused in a transaction, because it may
   * look up the address.
   */
  @Transactional(propagation = Propagation.NEVER)
  public StationResponse importStation(String callsign) {
    License license = requireLicense(Callsigns.normalize(callsign));
    return stationRecordService
        .findOrActivateStation(license)
        .orElseGet(() -> stationRecordService.createStation(license, findLocation(license)));
  }

  /** AC15: only FCC licenses. */
  private License requireLicense(String callsign) {
    License license =
        stationLicenseRepository
            .findByCallsign(requireType(callsign), callsign)
            .orElseThrow(() -> missingLicense(callsign));
    if (license.isDamaged()) {
      throw damagedLicense();
    }
    return license;
  }

  /** A license that wasn't imported because it can't be read is still Active. */
  private BusinessRuleException missingLicense(String callsign) {
    return stationLicenseRepository.isUnreadable(callsign)
        ? damagedLicense()
        : new BusinessRuleException(
            "NO_ACTIVE_LICENSE", "The FCC has no active license with this callsign.");
  }

  private static BusinessRuleException damagedLicense() {
    return new BusinessRuleException(
        "LICENSE_DAMAGED", "The FCC's data for this license can't be read.");
  }

  private static LicenseType requireType(String callsign) {
    return Arrays.stream(LicenseType.values())
        .filter(type -> type.allowsCallsign(callsign))
        .findFirst()
        .orElseThrow(() ->
            new BusinessRuleException(
                "INVALID_CALLSIGN", "This isn't an amateur or GMRS callsign."));
  }

  /** AC16: keeps whatever was found. */
  private LocationDto findLocation(License license) {
    return license.street() == null
        ? LocationDto.UNKNOWN
        : licenseAddressService.findLocation(license).location();
  }
}
