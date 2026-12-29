package com.ncm.app.service.license;

import com.ncm.app.config.FccLicenseSettings;
import com.ncm.app.dao.license.LicenseImportLock;
import com.ncm.app.dao.license.LicenseImportLockRepository;
import com.ncm.app.dao.license.LicenseRepository;
import com.ncm.app.model.license.LicenseType;
import java.util.Arrays;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Service;

/** Starts the import of the FCC's license files in the background (spec A2.3 §3.2). */
@Service
@RequiredArgsConstructor
public class LicenseImportService {

  private final LicenseImportLockRepository licenseImportLockRepository;
  private final LicenseImporter licenseImporter;
  private final LicenseRepository licenseRepository;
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

  private void importAndUnlock(LicenseImportLock lock) {
    try (lock) {
      licenseImporter.importLicenses();
    }
  }
}
