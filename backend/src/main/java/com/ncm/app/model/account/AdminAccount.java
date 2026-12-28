package com.ncm.app.model.account;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.UUID;
import lombok.Getter;

/** An Admin's login account. Never a User with extra rights (spec A2.2 §3.1). */
@Entity
@Table(name = "admin_account")
@Getter
public class AdminAccount {

  @Id private UUID id;

  private String email;
  private String passwordHash;

  private String firstName;
  private String lastName;

  /** An object, not a number, so that Spring Data sees a new account by its missing version. */
  @Version private Long version;

  protected AdminAccount() {}

  /** Expects the address as {@code EmailAddresses.normalize} writes it. */
  public AdminAccount(String email, String passwordHash) {
    this.id = UUID.randomUUID();
    this.email = email;
    this.passwordHash = passwordHash;
  }

  public void changePassword(String passwordHash) {
    this.passwordHash = passwordHash;
  }

  public void completeSetup(String firstName, String lastName, String passwordHash) {
    this.firstName = firstName;
    this.lastName = lastName;
    this.passwordHash = passwordHash;
  }
}
