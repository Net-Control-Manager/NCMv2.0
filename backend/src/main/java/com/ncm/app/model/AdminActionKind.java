package com.ncm.app.model;

import lombok.Getter;

/** What an Admin did (spec A2.2 AC26). The names are stored, so never rename or reuse one. */
@Getter
public enum AdminActionKind {
  /** By NCM itself, from the settings: the only kind without an Admin who did it. */
  FIRST_ADMIN_CREATED("First Admin created"),
  ADMIN_INVITED("Admin invited"),
  ADMIN_INVITATION_ACCEPTED("Invitation accepted"),
  /** Name, new password if one was needed, authenticator app and recovery codes together. */
  ADMIN_SETUP_COMPLETED("Admin's setup completed"),
  ADMIN_DETAILS_CHANGED("Admin's details changed"),
  ADMIN_EMAIL_CHANGE_REQUESTED("Change of an Admin's email address requested"),
  ADMIN_EMAIL_CHANGED("Admin's email address changed"),
  ADMIN_PASSWORD_RESET("Admin's password reset"),
  ADMIN_RECOVERY_CODE_USED("Recovery code used"),
  ADMIN_REMOVED("Admin removed"),
  USER_SUSPENDED("User suspended"),
  USER_UNSUSPENDED("User unsuspended"),
  USER_RESTORED("User restored"),
  USER_PASSWORD_RESET_REQUESTED("Password reset link for a User requested"),
  USER_EMAIL_CHANGE_REQUESTED("Change of a User's email address requested"),
  USER_AUTHENTICATOR_APP_REMOVED("User's authenticator app removed"),
  USER_STATION_RELEASED("User's Station released"),
  USER_IMPERSONATION_STARTED("Started to act as a User"),
  USER_IMPERSONATION_ENDED("Stopped acting as a User"),
  /** The detail is an {@link ImpersonatedChange}. */
  USER_CHANGED_WHILE_IMPERSONATED("Changed while acting as a User"),
  STATION_NAMES_CHANGED("Station's names changed"),
  STATION_PREVIOUS_CALLSIGN_ENTERED("Previous callsign of a Station entered"),
  STATION_LOCATION_RESET("Station's location reset to the license address"),
  STATION_LOCATION_TYPED("Station's location typed"),
  STATION_TOKEN_REVOKED("Callsign sign-in revoked"),
  /** Its name, type or callsign. */
  GROUP_INFORMATION_CHANGED("Group's information changed"),
  GROUP_FREQUENCIES_CHANGED("Group's frequencies changed"),
  /** The detail has the ID of the User. */
  GROUP_MANAGER_ADDED("Manager of a Group added"),
  GROUP_MANAGER_INVITED("Manager of a Group invited"),
  /** The detail has the ID of the User. */
  GROUP_MANAGER_REMOVED("Manager of a Group removed"),
  GROUP_INVITATION_WITHDRAWN("Invitation to a Group withdrawn"),
  GROUP_RESTORED("Group restored"),
  /** A Group Type, Net Type or Band. The detail says which of these, here and below. */
  DEFAULT_ENTRY_ADDED("Default entry added"),
  DEFAULT_ENTRY_RENAMED("Default entry renamed"),
  DEFAULT_ENTRY_REMOVED("Default entry removed"),
  SYSTEM_ERROR_SOLVED("Error marked as solved"),
  EMAIL_TEMPLATE_CHANGED("Email template changed"),
  EMAIL_LAYOUT_CHANGED("Layout of the emails changed"),
  /** Changes no account or token, so the subject is the Admin who did it. */
  FCC_LICENSE_IMPORT_STARTED("Import of FCC licenses started"),
  /** Never in the table of the others: it is recorded beside the keys, in their own database. */
  EXTERNAL_SERVICE_KEY_CHANGED("Service key changed");

  /** For the list of Admin actions. */
  private final String label;

  AdminActionKind(String label) {
    this.label = label;
  }
}
