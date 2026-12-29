package com.ncm.app.service.license;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ncm.app.dao.license.LicenseRepository;
import com.ncm.app.dao.license.LicenseStagingRepository;
import com.ncm.app.model.license.LicenseType;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** The one check that no file can fail: it needs a database that loses rows. */
class LicenseExchangeServiceTest {

  private final LicenseRepository licenseRepository = mock(LicenseRepository.class);
  private final LicenseExchangeService licenseExchangeService =
      new LicenseExchangeService(licenseRepository, mock(LicenseStagingRepository.class));

  @Test
  void AC5_refusesIfNotEveryRowThatWasReadIsSaved() {
    when(licenseRepository.countLicenses(LicenseType.GMRS)).thenReturn(10L, 9L);

    assertThatExceptionOfType(LicenseFileRefusedException.class)
        .isThrownBy(() ->
            licenseExchangeService.exchangeLicenses(
                LicenseType.GMRS, Instant.now(), new ActiveRows(10, 10)))
        .withMessage("10 licenses were read, but 9 were saved.");
    verify(licenseRepository, never()).saveFileDate(any(), any());
  }
}
