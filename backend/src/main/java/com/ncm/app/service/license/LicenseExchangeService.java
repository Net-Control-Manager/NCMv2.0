package com.ncm.app.service.license;

import com.ncm.app.dao.license.LicenseRepository;
import com.ncm.app.dao.license.LicenseStagingRepository;
import com.ncm.app.model.license.LicenseType;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Replaces the licenses with the staged ones, after the last checks (spec A2.3 AC5, AC6, AC9). */
@Service
@RequiredArgsConstructor
class LicenseExchangeService {

  private static final int SMALLEST_PERCENTAGE_LEFT = 90;
  private static final int MOST_UNUSABLE_PER_THOUSAND = 1;

  private final LicenseRepository licenseRepository;
  private final LicenseStagingRepository licenseStagingRepository;

  /**
   * AC9: in one transaction, so readers see either all old or all new licenses, and a refusal also
   * brings back the old backup.
   */
  @Transactional
  ImportedLicenses exchangeLicenses(LicenseType type, Instant fileDate, ActiveRows rows) {
    requireEveryHolder();
    requireNotManyFewer(licenseRepository.countLicenses(type), rows.usable());
    licenseRepository.backUpLicenses(type);
    licenseRepository.replaceLicenses(type);
    licenseRepository.replaceUnreadableLicenses(type);
    requireAllSaved(licenseRepository.countLicenses(type), rows.usable());
    long damaged = licenseRepository.countDamagedLicenses(type);
    requireFewUnusable(rows.skipped() + damaged, rows.total());
    licenseRepository.saveFileDate(type, fileDate);
    return new ImportedLicenses(rows.usable(), rows.skipped(), damaged);
  }

  private void requireEveryHolder() {
    long withoutHolder = licenseStagingRepository.countLicensesWithoutHolder();
    if (withoutHolder > 0) {
      throw new LicenseFileRefusedException(withoutHolder + " active licenses have no holder.");
    }
  }

  /** Also refuses a file without any license, because then the format must have changed. */
  private static void requireNotManyFewer(long current, long next) {
    if (next == 0 || next * 100 < current * SMALLEST_PERCENTAGE_LEFT) {
      throw new LicenseFileRefusedException(
          "The file has %d licenses, and NCM has %d now. More than 10%% fewer is refused."
              .formatted(next, current));
    }
  }

  private static void requireAllSaved(long saved, long read) {
    if (saved != read) {
      throw new LicenseFileRefusedException(
          "%d licenses were read, but %d were saved.".formatted(read, saved));
    }
  }

  private static void requireFewUnusable(long unusable, long total) {
    if (unusable * 1000 > total * MOST_UNUSABLE_PER_THOUSAND) {
      throw new LicenseFileRefusedException(
          "%d of %d active licenses can't be read completely. More than 0.1%% is refused."
              .formatted(unusable, total));
    }
  }
}
