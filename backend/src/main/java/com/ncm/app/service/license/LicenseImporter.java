package com.ncm.app.service.license;

import com.ncm.app.dao.license.LicenseRepository;
import com.ncm.app.dto.systemstatus.SystemErrorKind;
import com.ncm.app.exception.ExceptionSummary;
import com.ncm.app.model.license.LicenseType;
import com.ncm.app.service.email.AdminNoticeService;
import com.ncm.app.service.systemstatus.SystemErrorRecorder;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Downloads, checks and imports the license files, one after the other. Whoever calls it must hold
 * the import lock. The log never quotes a row (spec A2.3 AC14).
 */
@Slf4j
@Component
@RequiredArgsConstructor
class LicenseImporter {

  private final LicenseFileClient licenseFileClient;
  private final LicenseStagingService licenseStagingService;
  private final LicenseExchangeService licenseExchangeService;
  private final LicenseRepository licenseRepository;
  private final AdminNoticeService adminNoticeService;
  private final SystemErrorRecorder systemErrorRecorder;

  /** AC3: a problem with one file doesn't stop the other. */
  void importLicenses() {
    for (LicenseType type : LicenseType.values()) {
      importOrTellAdmins(type);
    }
  }

  private void importOrTellAdmins(LicenseType type) {
    try {
      downloadAndImport(type);
    } catch (LicenseFileRefusedException exception) {
      log.error("{} license import refused: {}", type.getLabel(), exception.getMessage());
      tellAdmins(type, exception.getMessage());
    } catch (RuntimeException exception) {
      log.error(
          "{} license import failed: {}",
          type.getLabel(),
          ExceptionSummary.withoutMessages(exception));
      tellAdmins(type, AdminNoticeService.UNEXPECTED_ERROR);
    }
  }

  private void tellAdmins(LicenseType type, String reason) {
    systemErrorRecorder.recordError(SystemErrorKind.LICENSE_IMPORT_FAILED, type.getLabel(), reason);
    adminNoticeService.sendToAdmins(
        "fcc-license-import-failed", Map.of("licenseType", type.getLabel(), "reason", reason));
  }

  private void downloadAndImport(LicenseType type) {
    Instant start = Instant.now();
    Path path = createTemporaryFile();
    try {
      licenseFileClient.download(type, path);
      importIfNewer(type, path, start);
    } finally {
      delete(path);
    }
  }

  private void importIfNewer(LicenseType type, Path path, Instant start) {
    try (LicenseFile file = LicenseFile.open(path)) {
      Instant fileDate = file.date();
      if (!isNewer(type, fileDate)) {
        log.info("{} license import skipped: no newer file than {}", type.getLabel(), fileDate);
        return;
      }
      file.requireComplete(type);
      ImportedLicenses result = importFile(type, file, fileDate);
      log.info(
          "{} license import done: file of {}, {} imported, {} skipped, {} damaged, {} seconds",
          type.getLabel(),
          fileDate,
          result.imported(),
          result.skipped(),
          result.damaged(),
          Duration.between(start, Instant.now()).toSeconds());
    }
  }

  private boolean isNewer(LicenseType type, Instant fileDate) {
    return licenseRepository.findFileDate(type).filter(last -> !fileDate.isAfter(last)).isEmpty();
  }

  private ImportedLicenses importFile(LicenseType type, LicenseFile file, Instant fileDate) {
    try {
      ActiveRows rows = licenseStagingService.stage(type, file);
      return licenseExchangeService.exchangeLicenses(type, fileDate, rows);
    } finally {
      licenseStagingService.clear();
    }
  }

  private static Path createTemporaryFile() {
    try {
      return Files.createTempFile("fcc-licenses-", ".zip");
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
  }

  private static void delete(Path path) {
    try {
      Files.delete(path);
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
  }
}
