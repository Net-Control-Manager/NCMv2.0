package com.ncm.app.task;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.ncm.app.service.station.TemporaryStationService;
import org.junit.jupiter.api.Test;

class TemporaryStationTaskTest {

  @Test
  void AC20_startsTheCleanup() {
    TemporaryStationService temporaryStationService = mock(TemporaryStationService.class);

    new TemporaryStationTask(temporaryStationService).endExpiredStations();

    verify(temporaryStationService).endExpiredStations();
  }
}
