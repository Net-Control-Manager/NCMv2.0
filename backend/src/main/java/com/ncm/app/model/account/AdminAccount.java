package com.ncm.app.model.account;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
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

  protected AdminAccount() {}
}
