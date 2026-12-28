package com.ncm;

import com.ncm.app.config.ConfigDatabase;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dto.ExternalServiceKeyName;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.service.externalservicekey.ExternalServiceKeyService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Enters made-up SMTP2Go keys, for tests that send emails to a mocked SMTP2Go. */
@Component
@RequiredArgsConstructor
public class TestEmailKeys {

  private final TestLogin testLogin;
  private final ExternalServiceKeyService externalServiceKeyService;
  private final ConfigDatabase configDatabase;

  public void set() throws Exception {
    testLogin.runWithCode(
        new AccountName(AccountKind.ADMIN, UUID.randomUUID()),
        () -> {
          externalServiceKeyService.updateKey(
              ExternalServiceKeyName.SMTP2GO_SENDER_ADDRESS, new SecretValue("ncm@example.org"));
          externalServiceKeyService.updateKey(
              ExternalServiceKeyName.SMTP2GO_API_KEY, new SecretValue("api-test"));
        });
  }

  /** As before an Admin enters them. */
  public void remove() {
    configDatabase.jdbcClient().sql("DELETE FROM external_service_key").update();
  }
}
