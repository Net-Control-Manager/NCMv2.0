package com.ncm.app.task;

import com.ncm.app.service.station.TemporaryStationService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class TemporaryStationTask {

  private final TemporaryStationService temporaryStationService;

  /** Every hour. An expired Station has no rights before that either (spec A2.5 AC20). */
  @Scheduled(cron = "0 0 * * * *")
  void endExpiredStations() {
    temporaryStationService.endExpiredStations();
  }
}
