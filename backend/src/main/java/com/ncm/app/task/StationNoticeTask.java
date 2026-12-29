package com.ncm.app.task;

import com.ncm.app.service.station.StationNoticeService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class StationNoticeTask {

  private final StationNoticeService stationNoticeService;

  /** Every day at 08:00 Central. */
  @Scheduled(cron = "0 0 8 * * *", zone = "America/Chicago")
  void sendNewStationsWithoutLocation() {
    stationNoticeService.sendNewStationsWithoutLocation();
  }
}
