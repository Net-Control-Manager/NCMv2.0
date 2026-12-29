package com.ncm.app.service.station;

import com.ncm.app.dao.station.StationRepository;
import com.ncm.app.model.station.Station;
import com.ncm.app.service.email.AdminNoticeService;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Tells Admins about Stations without a usable location (spec A2.4 AC22, AC23). The emails name
 * callsigns and reasons, never an address or coordinates.
 */
@Service
@RequiredArgsConstructor
public class StationNoticeService {

  /** Some email programs cut off long emails. */
  private static final int MAX_LISTED = 500;

  private final StationRepository stationRepository;
  private final StationRecordService stationRecordService;
  private final AdminNoticeService adminNoticeService;

  /**
   * AC22. Sends nothing if there are no failures.
   *
   * @param reasons by callsign
   */
  void sendUpdateFailures(Map<String, String> reasons) {
    if (reasons.isEmpty()) {
      return;
    }
    List<Map<String, String>> stations =
        reasons.entrySet().stream()
            .map(entry -> Map.of("callsign", entry.getKey(), "reason", entry.getValue()))
            .toList();
    adminNoticeService.sendToAdmins("station-updates-failed", listOf(stations));
  }

  /**
   * AC23: call this once a day. Sends nothing if there is no new Station without a location. If no
   * Admin got the email, the same Stations are in the next one.
   */
  public void sendNewStationsWithoutLocation() {
    List<Station> stations = stationRepository.findWithDueLocationNotice();
    if (stations.isEmpty()) {
      return;
    }
    List<Map<String, String>> callsigns =
        stations.stream().map(station -> Map.of("callsign", station.getCallsign())).toList();
    if (adminNoticeService.sendToAdmins("station-locations-missing", listOf(callsigns))) {
      stationRecordService.clearLocationNotices(
          stations.stream().limit(MAX_LISTED).map(Station::getId).toList());
    }
  }

  private static Map<String, Object> listOf(List<Map<String, String>> stations) {
    return Map.of(
        "count", stations.size(),
        "stations", stations.stream().limit(MAX_LISTED).toList(),
        "isShortened", stations.size() > MAX_LISTED);
  }
}
