package com.ncm.app.dao.account;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Changes the address of an account. Not with JPA, which would log an address in use. Expects
 * addresses as {@code EmailAddresses.normalize} writes them.
 *
 * <p>Both methods return false if the address is in use. The caller must then roll back.
 */
@Repository
@RequiredArgsConstructor
public class AccountEmailRepository {

  private static final String CHANGE_USER_IF_FREE =
      """
      UPDATE user_account SET email = :email, version = version + 1
      WHERE id = :id AND NOT EXISTS (SELECT 1 FROM user_account WHERE email = :email)
      """;

  private static final String CHANGE_ADMIN_IF_FREE =
      """
      UPDATE admin_account SET email = :email, version = version + 1
      WHERE id = :id AND NOT is_deleted
        AND NOT EXISTS (SELECT 1 FROM admin_account WHERE email = :email AND NOT is_deleted)
      """;

  private final JdbcClient jdbcClient;

  /** The address of a deleted User account is also in use. */
  public boolean changeUserEmailIfFree(UUID id, String email) {
    return changeIfFree(CHANGE_USER_IF_FREE, id, email);
  }

  /** The address of a removed Admin is free. */
  public boolean changeAdminEmailIfFree(UUID id, String email) {
    return changeIfFree(CHANGE_ADMIN_IF_FREE, id, email);
  }

  private boolean changeIfFree(String sql, UUID id, String email) {
    try {
      return jdbcClient.sql(sql).param("id", id).param("email", email).update() == 1;
    } catch (DuplicateKeyException exception) {
      // Someone else took the address at the same moment.
      return false;
    }
  }
}
