package com.ncm.app.service.license;

import com.ncm.app.config.FccLicenseSettings;
import com.ncm.app.dao.license.LicenseImportLock;
import com.ncm.app.dao.license.LicenseImportLockRepository;
import com.ncm.app.dao.license.LicenseRepository;
import com.ncm.app.model.license.LicenseType;
import com.ncm.app.service.station.StationSyncService;
import java.util.Arrays;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Service;

/**
 * Starts the import of the FCC's license files, and then the update of the Stations, in the
 * background (spec A2.3 §3.2, A2.4 AC17).
 */
@Service
@RequiredArgsConstructor
public class LicenseImportService {

  private final LicenseImportLockRepository licenseImportLockRepository;
  private final LicenseImporter licenseImporter;
  private final LicenseRepository licenseRepository;
  private final StationSyncService stationSyncService;
  private final FccLicenseSettings fccLicenseSettings;
  private final AsyncTaskExecutor applicationTaskExecutor;

  /** AC13: returns false, and does nothing, if an import is already running. */
  public boolean startImport() {
    Optional<LicenseImportLock> lock = licenseImportLockRepository.tryLock();
    lock.ifPresent(this::importInBackground);
    return lock.isPresent();
  }

  /** AC11: starts an import if a license table is empty, unless the settings turn that off. */
  public void startFirstImport() {
    if (fccLicenseSettings.importsWhenEmpty() && isAnyTableEmpty()) {
      startImport();
    }
  }

  private boolean isAnyTableEmpty() {
    return Arrays.stream(LicenseType.values())
        .anyMatch(type -> !licenseRepository.hasLicenses(type));
  }

  private void importInBackground(LicenseImportLock lock) {
    try {
      applicationTaskExecutor.execute(() -> importAndUnlock(lock));
    } catch (TaskRejectedException exception) {
      lock.close();
      throw exception;
    }
  }

  /**
   * The Stations are compared also if no file was imported, so that failed changes are tried again
   * every week (spec A2.4 AC17, AC20).
   */
  private void importAndUnlock(LicenseImportLock lock) {
    try (lock) {
      licenseImporter.importLicenses();
      stationSyncService.syncStations();
    }
  }
}
