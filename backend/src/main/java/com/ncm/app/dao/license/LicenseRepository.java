package com.ncm.app.dao.license;

import com.ncm.app.model.license.LicenseType;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The active FCC licenses, their backup, and which file they came from. */
@Repository
@RequiredArgsConstructor
public class LicenseRepository {

  private static final String INSERT_GMRS =
      """
      INSERT INTO gmrs_license (
        fcc_id, callsign, service_code, grant_date, expiry_date,
        entity_name, first_name, middle_initial, last_name, name_suffix,
        street, city, state, zip, po_box, attention_line, frn, is_damaged)
      SELECT fcc_id, callsign, service_code, grant_date, expiry_date,
        entity_name, first_name, middle_initial, last_name, name_suffix,
        street, city, upper(state), zip, po_box, attention_line, frn, is_damaged
      FROM license_staging JOIN license_holder_staging USING (fcc_id)
      """;

  /** A license without a row of amateur details is damaged too: it should always have one. */
  private static final String INSERT_AMATEUR =
      """
      INSERT INTO amateur_license (
        fcc_id, callsign, service_code, grant_date, expiry_date,
        entity_name, first_name, middle_initial, last_name, name_suffix,
        street, city, state, zip, po_box, attention_line, frn, is_damaged,
        operator_class, trustee_callsign, trustee_name, previous_callsign)
      SELECT fcc_id, callsign, service_code, grant_date, expiry_date,
        entity_name, first_name, middle_initial, last_name, name_suffix,
        street, city, upper(state), zip, po_box, attention_line, frn,
        holder.is_damaged OR coalesce(details.is_damaged, true),
        operator_class, trustee_callsign, trustee_name, previous_callsign
      FROM license_staging
        JOIN license_holder_staging holder USING (fcc_id)
        LEFT JOIN amateur_details_staging details USING (fcc_id)
      """;

  private final JdbcClient jdbcClient;

  public boolean hasLicenses(LicenseType type) {
    return jdbcClient
        .sql("SELECT EXISTS (SELECT 1 FROM " + table(type) + ")")
        .query(Boolean.class)
        .single();
  }

  public long countLicenses(LicenseType type) {
    return count("SELECT count(*) FROM " + table(type));
  }

  public long countDamagedLicenses(LicenseType type) {
    return count("SELECT count(*) FROM " + table(type) + " WHERE is_damaged");
  }

  /** Overwrites the older backup. */
  public void backUpLicenses(LicenseType type) {
    String table = table(type);
    update("DELETE FROM " + table + "_backup");
    update("INSERT INTO " + table + "_backup SELECT * FROM " + table);
  }

  /** With the ones in the staging tables. */
  public void replaceLicenses(LicenseType type) {
    update("DELETE FROM " + table(type));
    update(type == LicenseType.AMATEUR ? INSERT_AMATEUR : INSERT_GMRS);
  }

  /** With the ones in the staging table. They still count as licenses of their Stations. */
  public void replaceUnreadableLicenses(LicenseType type) {
    jdbcClient
        .sql("DELETE FROM unreadable_license WHERE license_type = ?")
        .param(type.name())
        .update();
    jdbcClient
        .sql(
            """
            INSERT INTO unreadable_license (license_type, fcc_id, callsign)
            SELECT ?, fcc_id, max(callsign) FROM unreadable_license_staging GROUP BY fcc_id
            """)
        .param(type.name())
        .update();
  }

  /** The date of the last imported file. Empty before the first import. */
  public Optional<Instant> findFileDate(LicenseType type) {
    return jdbcClient
        .sql("SELECT file_date FROM fcc_license_import WHERE license_type = ?")
        .param(type.name())
        .query(Timestamp.class)
        .optional()
        .map(Timestamp::toInstant);
  }

  /** Admins haven't been told yet that this file is old. */
  public void saveFileDate(LicenseType type, Instant fileDate) {
    jdbcClient
        .sql(
            """
            INSERT INTO fcc_license_import (license_type, file_date, imported_at)
            VALUES (:type, :fileDate, :now)
            ON CONFLICT (license_type) DO UPDATE
              SET file_date = EXCLUDED.file_date, imported_at = EXCLUDED.imported_at,
                is_age_notice_sent = false
            """)
        .param("type", type.name())
        .param("fileDate", Timestamp.from(fileDate))
        .param("now", Timestamp.from(Instant.now()))
        .update();
  }

  /** The date of the last imported file, if it is older and Admins haven't been told so. */
  public Optional<Instant> findUnreportedFileDate(LicenseType type, Instant olderThan) {
    return jdbcClient
        .sql(
            """
            SELECT file_date FROM fcc_license_import
            WHERE license_type = :type AND file_date < :olderThan AND NOT is_age_notice_sent
            """)
        .param("type", type.name())
        .param("olderThan", Timestamp.from(olderThan))
        .query(Timestamp.class)
        .optional()
        .map(Timestamp::toInstant);
  }

  /** Does nothing if a newer file was imported in the meantime. */
  public void markAgeNoticeSent(LicenseType type, Instant fileDate) {
    jdbcClient
        .sql(
            """
            UPDATE fcc_license_import SET is_age_notice_sent = true
            WHERE license_type = :type AND file_date = :fileDate
            """)
        .param("type", type.name())
        .param("fileDate", Timestamp.from(fileDate))
        .update();
  }

  private long count(String query) {
    return jdbcClient.sql(query).query(Long.class).single();
  }

  private void update(String statement) {
    jdbcClient.sql(statement).update();
  }

  static String table(LicenseType type) {
    return type == LicenseType.AMATEUR ? "amateur_license" : "gmrs_license";
  }
}
