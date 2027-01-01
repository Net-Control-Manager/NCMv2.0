package com.ncm.app.task;

import com.ncm.app.service.license.LicenseAgeNoticeService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class LicenseAgeNoticeTask {

  private final LicenseAgeNoticeService licenseAgeNoticeService;

  /** Every day at 08:00 Central. */
  @Scheduled(cron = "0 0 8 * * *", zone = "America/Chicago")
  void reportOldFiles() {
    licenseAgeNoticeService.reportOldFiles();
  }
}
