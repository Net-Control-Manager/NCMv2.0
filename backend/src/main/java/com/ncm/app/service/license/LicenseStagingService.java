package com.ncm.app.service.license;

import com.ncm.app.dao.license.LicenseStagingRepository;
import com.ncm.app.dao.license.StagingTable;
import com.ncm.app.model.license.LicenseType;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Puts a license file into the staging tables, where the rows of a license are found by its ID. Has
 * no transaction: the staging tables belong to the one import that is running.
 */
@Service
@RequiredArgsConstructor
class LicenseStagingService {

  private final LicenseStagingRepository licenseStagingRepository;

  /** Clears the tables first, in case NCM stopped during an earlier import. */
  ActiveRows stage(LicenseType type, LicenseFile file) {
    clear();
    long usable = copyActive(file, StagingTable.LICENSE, row -> LicenseRows.toLicense(type, row));
    copyActive(
        file, StagingTable.UNREADABLE_LICENSE, row -> LicenseRows.toUnreadableLicense(type, row));
    copy(file, LicenseFile.HOLDERS, StagingTable.LICENSE_HOLDER, LicenseRows::toHolder);
    if (type == LicenseType.AMATEUR) {
      copy(
          file,
          LicenseFile.AMATEUR_DETAILS,
          StagingTable.AMATEUR_DETAILS,
          LicenseRows::toAmateurDetails);
    }
    return new ActiveRows(countActive(file), usable);
  }

  void clear() {
    licenseStagingRepository.deleteAll();
  }

  private long copyActive(
      LicenseFile file, StagingTable table, Function<String[], Optional<List<String>>> toRow) {
    return copy(
        file,
        LicenseFile.LICENSES,
        table,
        row -> LicenseRows.isActive(row) ? toRow.apply(row) : Optional.empty());
  }

  private long copy(
      LicenseFile file,
      String member,
      StagingTable table,
      Function<String[], Optional<List<String>>> toRow) {
    try (Stream<String[]> rows = file.rows(member)) {
      return licenseStagingRepository.copyRows(table, rows.map(toRow).flatMap(Optional::stream));
    }
  }

  private static long countActive(LicenseFile file) {
    try (Stream<String[]> rows = file.rows(LicenseFile.LICENSES)) {
      return rows.filter(LicenseRows::isActive).count();
    }
  }
}
