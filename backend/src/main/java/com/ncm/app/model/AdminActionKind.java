package com.ncm.app.model;

/** What an Admin did (spec A2.2 AC26). The names are stored, so never rename or reuse one. */
public enum AdminActionKind {
  /** By NCM itself, from the settings: the only kind without an Admin who did it. */
  FIRST_ADMIN_CREATED,
  ADMIN_INVITED,
  ADMIN_INVITATION_ACCEPTED,
  /** Name, new password if one was needed, authenticator app and recovery codes together. */
  ADMIN_SETUP_COMPLETED,
  ADMIN_DETAILS_CHANGED,
  ADMIN_EMAIL_CHANGE_REQUESTED,
  ADMIN_EMAIL_CHANGED,
  ADMIN_PASSWORD_RESET,
  ADMIN_RECOVERY_CODE_USED,
  ADMIN_REMOVED,
  USER_SUSPENDED,
  USER_UNSUSPENDED,
  USER_RESTORED,
  STATION_TOKEN_REVOKED,
  SYSTEM_ERROR_SOLVED,
  /** Changes no account or token, so the subject is the Admin who did it. */
  FCC_LICENSE_IMPORT_STARTED
}
