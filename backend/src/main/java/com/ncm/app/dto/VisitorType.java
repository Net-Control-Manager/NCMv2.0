package com.ncm.app.dto;

/** Who is using this browser (spec A2.1 AC20). */
public enum VisitorType {
  GUEST,
  /** Signed in with a callsign, without an account. */
  STATION,
  USER,
  ADMIN
}
