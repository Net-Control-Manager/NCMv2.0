package com.ncm.app.task;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.ncm.app.service.license.LicenseAgeNoticeService;
import org.junit.jupiter.api.Test;

class LicenseAgeNoticeTaskTest {

  @Test
  void AC16_startsTheReport() {
    LicenseAgeNoticeService licenseAgeNoticeService = mock(LicenseAgeNoticeService.class);

    new LicenseAgeNoticeTask(licenseAgeNoticeService).reportOldFiles();

    verify(licenseAgeNoticeService).reportOldFiles();
  }
}
