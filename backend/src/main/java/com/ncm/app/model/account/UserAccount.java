package com.ncm.app.model.account;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.UUID;
import lombok.Getter;

/** A User's login account (spec A2.2 §3.1). Never has Admin rights. */
@Entity
@Table(name = "user_account")
@Getter
public class UserAccount {

  @Id private UUID id;

  private String email;
  private String passwordHash;

  /** Optional. */
  private String phoneNumber;

  private boolean isSuspended;
  private boolean isDeleted;

  /** Whether 2FA codes by email are on. */
  private boolean usesEmailCodes;

  /** Whether codes by email are refused until the next login with the app (AC24). */
  private boolean mustUseApp;

  /** Whether Night mode is on. Null until the User chooses. */
  private Boolean isDarkMode;

  /** The User's own amateur Station (spec A2.4 AC6). Null until the User claims it. */
  private Long hamStationId;

  /** The User's own GMRS Station. Null until the User claims it. */
  private Long gmrsStationId;

  @Version private long version;

  protected UserAccount() {}

  /** Expects the address as {@code EmailAddresses.normalize} writes it. */
  public UserAccount(String email, String passwordHash, String phoneNumber) {
    this.id = UUID.randomUUID();
    this.email = email;
    this.passwordHash = passwordHash;
    this.phoneNumber = phoneNumber;
  }

  public void changePassword(String passwordHash) {
    this.passwordHash = passwordHash;
  }

  /** Null removes the number. */
  public void changePhoneNumber(String phoneNumber) {
    this.phoneNumber = phoneNumber;
  }

  public void changeDarkMode(boolean isDarkMode) {
    this.isDarkMode = isDarkMode;
  }

  public void turnOnEmailCodes() {
    this.usesEmailCodes = true;
  }

  public void turnOffEmailCodes() {
    this.usesEmailCodes = false;
  }

  public void requireApp() {
    this.mustUseApp = true;
  }

  public void stopRequiringApp() {
    this.mustUseApp = false;
  }

  public void markDeleted() {
    this.isDeleted = true;
  }

  public void restore() {
    this.isDeleted = false;
  }

  public void suspend() {
    this.isSuspended = true;
  }

  public void unsuspend() {
    this.isSuspended = false;
  }
}
