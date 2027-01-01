package com.ncm.app.service.station;

import com.ncm.app.dao.license.LicenseRepository;
import com.ncm.app.dao.license.StationLicenseRepository;
import com.ncm.app.dao.station.StationRepository;
import com.ncm.app.dto.systemstatus.SystemErrorKind;
import com.ncm.app.exception.ExceptionSummary;
import com.ncm.app.model.license.LicenseType;
import com.ncm.app.service.email.AdminNoticeService;
import com.ncm.app.service.systemstatus.SystemErrorRecorder;
import java.util.Map;
import java.util.TreeMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Brings the Stations up to date with the FCC licenses (spec A2.4 AC17 to AC22). The log never
 * names a Station.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StationSyncService {

  private final LicenseRepository licenseRepository;
  private final StationLicenseRepository stationLicenseRepository;
  private final StationRepository stationRepository;
  private final StationRecordService stationRecordService;
  private final StationUpdateService stationUpdateService;
  private final StationNoticeService stationNoticeService;
  private final SystemErrorRecorder systemErrorRecorder;

  /** Never throws, so that a problem here doesn't look like a problem of the import before it. */
  public void syncStations() {
    Map<String, String> failures = new TreeMap<>();
    for (LicenseType type : LicenseType.values()) {
      syncOrLogFailure(type, failures);
    }
    log.info("Update of the Stations done: {} failed", failures.size());
    failures.forEach(this::recordFailure);
    tellAdmins(failures);
  }

  private void recordFailure(String subject, String reason) {
    systemErrorRecorder.recordError(SystemErrorKind.STATION_UPDATE_FAILED, subject, reason);
  }

  private void tellAdmins(Map<String, String> failures) {
    try {
      stationNoticeService.sendUpdateFailures(failures);
    } catch (RuntimeException exception) {
      log.error(
          "The email about the Stations failed: {}", ExceptionSummary.withoutMessages(exception));
      systemErrorRecorder.recordIfUnexpected(exception);
    }
  }

  private void syncOrLogFailure(LicenseType type, Map<String, String> failures) {
    try {
      syncStationsOf(type, failures);
    } catch (RuntimeException exception) {
      log.error(
          "The update of {} Stations stopped: {}",
          type.getLabel(),
          ExceptionSummary.withoutMessages(exception));
      recordFailure(
          type.getLabel() + " Stations", "The update stopped. NCM's log has the details.");
    }
  }

  /**
   * First deactivates, so that callsigns are free for their new holders.
   *
   * @param failures reasons by callsign
   */
  private void syncStationsOf(LicenseType type, Map<String, String> failures) {
    if (!licenseRepository.hasLicenses(type)) {
      return; // AC19: then something is wrong with the licenses, not with the Stations.
    }
    deactivateStations(type, failures);
    activateStations(type, failures);
    updateStations(type, failures);
  }

  private void deactivateStations(LicenseType type, Map<String, String> failures) {
    stationRepository
        .findAllById(stationLicenseRepository.findIdsOfStationsWithoutTheirLicense(type))
        .forEach(station ->
            attempt(
                station.getCallsign(),
                failures,
                () -> stationRecordService.deactivateStation(station.getId())));
  }

  private void activateStations(LicenseType type, Map<String, String> failures) {
    stationLicenseRepository
        .findLicensesOfDeactivatedStations(type)
        .forEach(license ->
            attempt(
                license.callsign(),
                failures,
                () -> stationRecordService.findOrActivateStation(license)));
  }

  private void updateStations(LicenseType type, Map<String, String> failures) {
    stationLicenseRepository
        .findLicensesOfActiveStations(type)
        .forEach(license ->
            attempt(
                license.callsign(),
                failures,
                () ->
                    stationUpdateService
                        .updateStation(license)
                        .ifPresent(reason -> failures.put(license.callsign(), reason))));
  }

  /** AC20: a problem with one Station doesn't stop the others. */
  private static void attempt(String callsign, Map<String, String> failures, Runnable change) {
    try {
      change.run();
    } catch (RuntimeException exception) {
      log.error("The update of a Station failed: {}", ExceptionSummary.withoutMessages(exception));
      failures.put(callsign, AdminNoticeService.UNEXPECTED_ERROR);
    }
  }
}
