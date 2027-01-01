package com.ncm.app.model.account;

import com.ncm.app.model.license.LicenseType;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;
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

  /** Whether the User switched from their ham to their GMRS Station (spec A2.5 AC10). */
  private boolean isGmrsStationChosen;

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

  /** The ham one first. */
  public List<Long> getStationIds() {
    return Stream.of(hamStationId, gmrsStationId).filter(Objects::nonNull).toList();
  }

  /** The one that the User acts as first: the ham Station until they switch (spec A2.5 AC10). */
  public List<Long> getStationIdsByChoice() {
    return isGmrsStationChosen ? getStationIds().reversed() : getStationIds();
  }

  public boolean hasStation(LicenseType type) {
    return (type == LicenseType.GMRS ? gmrsStationId : hamStationId) != null;
  }

  /** Expects a Station of this type that nobody has claimed. */
  public void claimStation(LicenseType type, long stationId) {
    if (type == LicenseType.GMRS) {
      this.gmrsStationId = stationId;
    } else {
      this.hamStationId = stationId;
    }
  }

  public void releaseStation(long stationId) {
    if (Objects.equals(gmrsStationId, stationId)) {
      this.gmrsStationId = null;
      this.isGmrsStationChosen = false;
    } else {
      this.hamStationId = null;
    }
  }

  public void chooseStation(LicenseType type) {
    this.isGmrsStationChosen = type == LicenseType.GMRS;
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
