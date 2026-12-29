package com.ncm.app.dto.systemstatus;

/** What can go wrong (spec A2.7 AC22). The names are stored, so never rename or reuse one. */
public enum SystemErrorKind {
  /** The subject is the callsign of a new Station, never its address. */
  ADDRESS_LOOKUP_FAILED,
  /** The subject is the callsign. */
  LICENSE_UNUSABLE,
  /** The subject is the callsign, or a type of licenses if the update stopped. */
  STATION_UPDATE_FAILED,
  /** The subject is the type of licenses. */
  LICENSE_IMPORT_FAILED,
  /** The subject is the key of the template, never an address. */
  EMAIL_FAILED,
  /** The subject is the class of the exception and where NCM's code met it. */
  UNEXPECTED_ERROR
}
