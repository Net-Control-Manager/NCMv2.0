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

  /** An object, not a number, so that Spring Data sees a new account by its missing version. */
  @Version private Long version;

  protected UserAccount() {}

  /** Expects the address as {@code EmailAddresses.normalize} writes it. */
  public UserAccount(String email, String passwordHash, String phoneNumber) {
    this.id = UUID.randomUUID();
    this.email = email;
    this.passwordHash = passwordHash;
    this.phoneNumber = phoneNumber;
  }
}
