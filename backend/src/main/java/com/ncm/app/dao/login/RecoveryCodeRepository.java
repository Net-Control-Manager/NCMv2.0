package com.ncm.app.dao.login;

import java.util.Collection;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class RecoveryCodeRepository {

  private final JdbcClient jdbcClient;

  public void replaceCodes(String accountName, Collection<String> codeHashes) {
    deleteCodes(accountName);
    for (String codeHash : codeHashes) {
      jdbcClient
          .sql("INSERT INTO recovery_code (account_name, code_hash) VALUES (?, ?)")
          .param(accountName)
          .param(codeHash)
          .update();
    }
  }

  public void deleteCodes(String accountName) {
    jdbcClient.sql("DELETE FROM recovery_code WHERE account_name = ?").param(accountName).update();
  }

  /** Returns false if the account has no such code. One statement, so a code can't work twice. */
  public boolean deleteCode(String accountName, String codeHash) {
    return jdbcClient
            .sql("DELETE FROM recovery_code WHERE account_name = ? AND code_hash = ?")
            .param(accountName)
            .param(codeHash)
            .update()
        == 1;
  }
}
