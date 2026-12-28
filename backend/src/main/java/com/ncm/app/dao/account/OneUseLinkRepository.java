package com.ncm.app.dao.account;

import com.ncm.app.model.account.LinkPurpose;
import com.ncm.app.model.account.OneUseLink;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class OneUseLinkRepository {

  // One statement, so two requests at the same time can't leave two working links.
  private static final String SAVE_LATEST =
      """
      INSERT INTO one_use_link (token_hash, purpose, holder, new_email, expires_at)
      VALUES (:tokenHash, :purpose, :holder, :newEmail, :expiresAt)
      ON CONFLICT (purpose, holder) WHERE purpose <> 'SIGN_UP' DO UPDATE
        SET token_hash = EXCLUDED.token_hash,
            new_email = EXCLUDED.new_email,
            expires_at = EXCLUDED.expires_at
      """;

  private static final String DELETE_WORKING =
      """
      DELETE FROM one_use_link
      WHERE token_hash = :tokenHash AND purpose = :purpose AND expires_at > :now
      RETURNING token_hash, purpose, holder, new_email, expires_at
      """;

  private final JdbcClient jdbcClient;

  /** Replaces the holder's earlier link for the same purpose, except for sign-up. */
  public void saveLatest(OneUseLink link) {
    jdbcClient
        .sql(SAVE_LATEST)
        .param("tokenHash", link.tokenHash())
        .param("purpose", link.purpose().name())
        .param("holder", link.holder())
        .param("newEmail", link.newEmail())
        .param("expiresAt", Timestamp.from(link.expiresAt()))
        .update();
  }

  /** Empty if no such link works now. One statement, so a link can't be used twice. */
  public Optional<OneUseLink> deleteWorking(String tokenHash, LinkPurpose purpose, Instant now) {
    return jdbcClient
        .sql(DELETE_WORKING)
        .param("tokenHash", tokenHash)
        .param("purpose", purpose.name())
        .param("now", Timestamp.from(now))
        .query(OneUseLink.class)
        .optional();
  }

  public void delete(LinkPurpose purpose, String holder) {
    jdbcClient
        .sql("DELETE FROM one_use_link WHERE purpose = ? AND holder = ?")
        .param(purpose.name())
        .param(holder)
        .update();
  }

  public void deleteExpired(Instant now) {
    jdbcClient
        .sql("DELETE FROM one_use_link WHERE expires_at <= ?")
        .param(Timestamp.from(now))
        .update();
  }
}
