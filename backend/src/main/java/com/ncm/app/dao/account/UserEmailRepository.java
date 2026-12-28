package com.ncm.app.dao.account;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Changes the address of a User account. Not with JPA, which would log an address in use. */
@Repository
@RequiredArgsConstructor
public class UserEmailRepository {

  private static final String CHANGE_IF_FREE =
      """
      UPDATE user_account SET email = :email, version = version + 1
      WHERE id = :id AND NOT EXISTS (SELECT 1 FROM user_account WHERE email = :email)
      """;

  private final JdbcClient jdbcClient;

  /**
   * Returns false if any account has the address, also a deleted one. The caller must then roll
   * back.
   *
   * @param email as {@code EmailAddresses.normalize} writes it
   */
  public boolean changeEmailIfFree(UUID id, String email) {
    try {
      return jdbcClient.sql(CHANGE_IF_FREE).param("id", id).param("email", email).update() == 1;
    } catch (DuplicateKeyException exception) {
      // Someone else took the address at the same moment.
      return false;
    }
  }
}
