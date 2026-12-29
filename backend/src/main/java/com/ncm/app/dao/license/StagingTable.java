package com.ncm.app.dao.license;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** The tables that hold the file being imported. Rows have their values in this column order. */
@Getter(AccessLevel.PACKAGE)
@RequiredArgsConstructor
public enum StagingTable {
  LICENSE("license_staging", "fcc_id, callsign, service_code, grant_date, expiry_date"),
  UNREADABLE_LICENSE("unreadable_license_staging", "fcc_id, callsign"),
  LICENSE_HOLDER(
      "license_holder_staging",
      "fcc_id, is_damaged, entity_name, first_name, middle_initial, last_name, name_suffix,"
          + " street, city, state, zip, po_box, attention_line, frn"),
  AMATEUR_DETAILS(
      "amateur_details_staging",
      "fcc_id, is_damaged, operator_class, trustee_callsign, trustee_name, previous_callsign");

  private final String tableName;
  private final String columns;
}
