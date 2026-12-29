package com.ncm.app.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.ncm.app.service.station.StationNoticeService;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;

class StationNoticeTaskTest {

  private final StationNoticeService stationNoticeService = mock(StationNoticeService.class);

  @Test
  void AC23_startsTheDailyEmail() {
    new StationNoticeTask(stationNoticeService).sendNewStationsWithoutLocation();

    verify(stationNoticeService).sendNewStationsWithoutLocation();
  }

  /** 08:00 Central is 14:00 UTC in winter and 13:00 UTC in summer. */
  @ParameterizedTest
  @CsvSource({
    "2026-12-28T15:00:00Z, 2026-12-29T14:00:00Z",
    "2027-07-01T12:00:00Z, 2027-07-01T13:00:00Z"
  })
  void AC23_runsOnceADayAtEightCentralTime(Instant now, Instant expected)
      throws NoSuchMethodException {
    Scheduled schedule =
        StationNoticeTask.class
            .getDeclaredMethod("sendNewStationsWithoutLocation")
            .getAnnotation(Scheduled.class);

    ZonedDateTime next =
        CronExpression.parse(schedule.cron()).next(now.atZone(ZoneId.of(schedule.zone())));

    assertThat(next.toInstant()).isEqualTo(expected);
  }
}
