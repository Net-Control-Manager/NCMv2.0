package com.ncm.app.model.account;

import jakarta.persistence.Column;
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

  /** Null until an invited Admin opens the link. */
  private String passwordHash;

  /** False while the password is the first Admin's initial one, which someone else may know. */
  private boolean isPasswordChosen;

  private String firstName;
  private String lastName;

  /** Optional. */
  private String phoneNumber;

  /**
   * Nobody else can change an owner, and nobody can remove one (spec A2.7 AC28). Never updated from
   * here, so only a command in the database adds an owner.
   */
  @Column(updatable = false)
  private boolean isOwner;

  private boolean isDeleted;

  /** An object, not a number, so that Spring Data sees a new account by its missing version. */
  @Version private Long version;

  protected AdminAccount() {}

  /**
   * Expects the address as {@code EmailAddresses.normalize} writes it.
   *
   * @param passwordHash of an initial password, or null for an invited Admin
   */
  public AdminAccount(String email, String passwordHash) {
    this.id = UUID.randomUUID();
    this.email = email;
    this.passwordHash = passwordHash;
  }

  /** The first Admin is the owner. */
  public static AdminAccount firstAdmin(String email, String passwordHash) {
    AdminAccount firstAdmin = new AdminAccount(email, passwordHash);
    firstAdmin.isOwner = true;
    return firstAdmin;
  }

  /** To one that the Admin chose. */
  public void changePassword(String passwordHash) {
    this.passwordHash = passwordHash;
    this.isPasswordChosen = true;
  }

  public void changeName(String firstName, String lastName) {
    this.firstName = firstName;
    this.lastName = lastName;
  }

  /** Null removes the number. */
  public void changePhoneNumber(String phoneNumber) {
    this.phoneNumber = phoneNumber;
  }

  public void markDeleted() {
    this.isDeleted = true;
  }
}
