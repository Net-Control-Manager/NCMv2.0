package com.ncm.app.service.station;

import com.ncm.app.dao.license.StationLicenseRepository;
import com.ncm.app.dto.systemstatus.SystemErrorKind;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.ConflictException;
import com.ncm.app.model.license.License;
import com.ncm.app.model.license.LicenseAddress;
import com.ncm.app.model.license.LicenseType;
import com.ncm.app.model.station.Station;
import com.ncm.app.service.systemstatus.SystemErrorRecorder;
import java.util.Arrays;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Finds the FCC license that a Station is made from, and refuses callsigns without a usable one.
 */
@Service
@RequiredArgsConstructor
class StationLicenseService {

  private static final String DAMAGED = "The FCC's data for this license can't be read.";

  private final StationLicenseRepository stationLicenseRepository;
  private final SystemErrorRecorder systemErrorRecorder;

  /** AC15: only FCC licenses. */
  License requireLicense(String callsign) {
    License license =
        stationLicenseRepository
            .findByCallsign(requireType(callsign), callsign)
            .orElseThrow(() -> missingLicense(callsign));
    if (license.isDamaged()) {
      throw damagedLicense(callsign);
    }
    return license;
  }

  /** A license that wasn't imported because it can't be read is still Active. */
  private BusinessRuleException missingLicense(String callsign) {
    return stationLicenseRepository.isUnreadable(callsign)
        ? damagedLicense(callsign)
        : new BusinessRuleException(
            "NO_ACTIVE_LICENSE", "The FCC has no active license with this callsign.");
  }

  /** The licensee can't do anything about it, so the Admins learn of it too (spec A2.7 AC22). */
  private BusinessRuleException damagedLicense(String callsign) {
    systemErrorRecorder.recordError(SystemErrorKind.LICENSE_UNUSABLE, callsign, DAMAGED);
    return new BusinessRuleException("LICENSE_DAMAGED", DAMAGED);
  }

  /** Empty if the Station's own license ended or can't be read. */
  Optional<License> findLicenseOf(Station station) {
    return stationLicenseRepository
        .findByCallsign(station.getLicenseType(), station.getCallsign())
        .filter(license -> license.fccId() == station.getId() && !license.isDamaged());
  }

  /**
   * The callsign itself, or the current one of the licensee whose Station was replaced (spec A2.6
   * AC3).
   */
  String findCurrentCallsign(String callsign) {
    return stationLicenseRepository.findReplacingCallsign(callsign).orElse(callsign);
  }

  /** Empty if the callsign has no license that a User can claim (spec A2.5 AC3). */
  Optional<LicenseAddress> findAddress(String callsign) {
    return findType(callsign).flatMap(type -> stationLicenseRepository.findAddress(type, callsign));
  }

  private static Optional<LicenseType> findType(String callsign) {
    return Arrays.stream(LicenseType.values())
        .filter(type -> type.allowsCallsign(callsign))
        .findFirst();
  }

  private static LicenseType requireType(String callsign) {
    return findType(callsign)
        .orElseThrow(() ->
            new BusinessRuleException(
                "INVALID_CALLSIGN", "This isn't an amateur or GMRS callsign."));
  }

  /** AC14, AC15: an import may have finished since this license was read. */
  void requireSameHolder(License license) {
    if (requireLicense(license.callsign()).fccId() != license.fccId()) {
      throw new ConflictException("This callsign has just got a new holder. Try again.");
    }
  }
}
