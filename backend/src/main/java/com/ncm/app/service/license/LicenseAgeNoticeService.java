package com.ncm.app.service.license;

import com.ncm.app.dao.license.LicenseRepository;
import com.ncm.app.model.license.LicenseType;
import com.ncm.app.service.email.AdminNoticeService;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Tells Admins that NCM hasn't got a newer license file for a long time (spec A2.3 AC16). */
@Service
@RequiredArgsConstructor
public class LicenseAgeNoticeService {

  private static final Duration OLD = Duration.ofDays(21);
  private static final DateTimeFormatter DATE =
      DateTimeFormatter.ofPattern("MMMM d, uuuu", Locale.US).withZone(ZoneId.of("America/Chicago"));

  private final LicenseRepository licenseRepository;
  private final AdminNoticeService adminNoticeService;

  /** Call this once a day. If no Admin got the email, it is sent again the next time. */
  public void reportOldFiles() {
    for (LicenseType type : LicenseType.values()) {
      licenseRepository
          .findUnreportedFileDate(type, Instant.now().minus(OLD))
          .ifPresent(fileDate -> reportOldFile(type, fileDate));
    }
  }

  private void reportOldFile(LicenseType type, Instant fileDate) {
    Map<String, String> values =
        Map.of("licenseType", type.getLabel(), "fileDate", DATE.format(fileDate));
    if (adminNoticeService.sendToAdmins("fcc-license-file-old", values)) {
      licenseRepository.markAgeNoticeSent(type, fileDate);
    }
  }
}
