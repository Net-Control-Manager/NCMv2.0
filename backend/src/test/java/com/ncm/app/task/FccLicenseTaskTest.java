package com.ncm.app.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.ncm.app.service.license.LicenseImportService;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;

class FccLicenseTaskTest {

  private final LicenseImportService licenseImportService = mock(LicenseImportService.class);
  private final FccLicenseTask task = new FccLicenseTask(licenseImportService);

  @Test
  void AC3_startsTheWeeklyImport() {
    task.importLicenses();

    verify(licenseImportService).startImport();
  }

  /** 01:00 Central is 07:00 UTC in winter and 06:00 UTC in summer. */
  @ParameterizedTest
  @CsvSource({
    "2026-12-28T12:00:00Z, 2027-01-04T07:00:00Z",
    "2027-03-08T12:00:00Z, 2027-03-15T06:00:00Z",
    "2027-11-01T12:00:00Z, 2027-11-08T07:00:00Z"
  })
  void AC3_runsOnMondayAtOneCentralTimeAllYear(Instant now, Instant expected)
      throws NoSuchMethodException {
    Scheduled schedule =
        FccLicenseTask.class.getDeclaredMethod("importLicenses").getAnnotation(Scheduled.class);

    ZonedDateTime next =
        CronExpression.parse(schedule.cron()).next(now.atZone(ZoneId.of(schedule.zone())));

    assertThat(next.toInstant()).isEqualTo(expected);
  }

  @Test
  void AC11_startsTheFirstImportWhenTheBackendStarts() {
    task.run(new DefaultApplicationArguments());

    verify(licenseImportService).startFirstImport();
  }
}
