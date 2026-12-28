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

  public void turnOnEmailCodes() {
    this.usesEmailCodes = true;
  }
}
