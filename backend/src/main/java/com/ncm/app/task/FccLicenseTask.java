package com.ncm.app.task;

import com.ncm.app.service.license.LicenseImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** The migrate step never runs this, because it doesn't start the app (decision 0002). */
@Component
@RequiredArgsConstructor
class FccLicenseTask implements ApplicationRunner {

  private final LicenseImportService licenseImportService;

  /** Once, when the backend starts. */
  @Override
  public void run(ApplicationArguments arguments) {
    licenseImportService.startFirstImport();
  }

  /** Every Monday at 01:00 Central, some hours after the FCC publishes its files. */
  @Scheduled(cron = "0 0 1 * * MON", zone = "America/Chicago")
  void importLicenses() {
    licenseImportService.startImport();
  }
}
