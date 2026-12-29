package com.ncm.app.service.externalservicekey;

import static com.ncm.CsrfToken.csrfToken;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.IntegrationTest;
import com.ncm.TestLogin;
import com.ncm.app.config.ConfigDatabase;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dto.ExternalServiceKeyName;
import com.ncm.app.dto.SecretValue;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@ExtendWith(OutputCaptureExtension.class)
class ExternalServiceKeyServiceIntegrationTest extends IntegrationTest {

  private static final ExternalServiceKeyName KEY = ExternalServiceKeyName.SMTP2GO_API_KEY;
  private static final String KEYS = "/api/v1/admin/external-service-keys";
  private static final SecretValue NEW_VALUE = new SecretValue("api-refused");

  private final ExternalServiceKeyService service;
  private final JdbcClient configJdbc;
  private final TestLogin testLogin;
  private final MockMvc mockMvc;
  private final AccountName admin = new AccountName(AccountKind.ADMIN, UUID.randomUUID());
  private final AccountName user = new AccountName(AccountKind.USER, UUID.randomUUID());

  @Autowired
  ExternalServiceKeyServiceIntegrationTest(
      ExternalServiceKeyService service,
      ConfigDatabase configDatabase,
      TestLogin testLogin,
      MockMvc mockMvc) {
    this.service = service;
    this.configJdbc = configDatabase.jdbcClient();
    this.testLogin = testLogin;
    this.mockMvc = mockMvc;
  }

  @Test
  void AC4_storesTheValueEncryptedNeverInPlainText(CapturedOutput log) throws Exception {
    updateKey(new SecretValue("api-plain-text-check"));

    byte[] stored =
        configJdbc
            .sql("SELECT ciphertext FROM external_service_key WHERE key_name = ?")
            .param(KEY.name())
            .query(byte[].class)
            .single();
    assertThat(new String(stored, StandardCharsets.ISO_8859_1))
        .doesNotContain("api-plain-text-check");
    assertThat(log.getOut())
        .contains("External Service Key SMTP2GO_API_KEY updated")
        .doesNotContain("api-plain-text-check");
  }

  @Test
  void AC6_nextReadReturnsTheUpdatedValueWithoutRestart() throws Exception {
    updateKey(new SecretValue("api-first"));
    assertThat(service.requireKeyValue(KEY).value()).isEqualTo("api-first");

    updateKey(new SecretValue("api-second"));
    assertThat(service.requireKeyValue(KEY).value()).isEqualTo("api-second");
  }

  @Test
  void AC7_everyChangeWritesAnAuditRowWithoutTheValue() throws Exception {
    int before = auditRowCount();

    updateKey(new SecretValue("api-audit-one"));
    updateKey(new SecretValue("api-audit-two"));

    assertThat(auditRowCount()).isEqualTo(before + 2);
    assertThat(
            configJdbc
                .sql("SELECT column_name FROM information_schema.columns WHERE table_name = ?")
                .param("external_service_key_change")
                .query(String.class)
                .list())
        .containsExactlyInAnyOrder("id", "key_name", "changed_at", "admin_id");
  }

  @Test
  void AC7_auditRowsCannotBeChangedOrDeleted() throws Exception {
    updateKey(new SecretValue("api-audit-locked"));

    assertThatThrownBy(() -> configJdbc.sql("DELETE FROM external_service_key_change").update())
        .rootCause()
        .hasMessageContaining("permission denied for table external_service_key_change");
    assertThatThrownBy(() ->
            configJdbc.sql("UPDATE external_service_key_change SET key_name = 'other'").update())
        .rootCause()
        .hasMessageContaining("permission denied for table external_service_key_change");
  }

  @Test
  void AC16_theServiceItselfRefusesEveryoneButAFullyLoggedInAdmin() throws Exception {
    int before = auditRowCount();

    assertThatExceptionOfType(AuthenticationCredentialsNotFoundException.class)
        .isThrownBy(service::listKeyStatuses);
    assertThatExceptionOfType(AuthenticationCredentialsNotFoundException.class)
        .isThrownBy(() -> service.updateKey(KEY, NEW_VALUE));
    testLogin.runWithCode(user, this::assertServiceRefuses);
    testLogin.runWithoutCode(admin, this::assertServiceRefuses);

    assertThat(auditRowCount()).isEqualTo(before);
  }

  @Test
  void AC16_theEndpointsRefuseEveryoneButAFullyLoggedInAdmin() throws Exception {
    mockMvc.perform(get(KEYS)).andExpect(status().isUnauthorized());
    mockMvc.perform(putKey("api-guest")).andExpect(status().isUnauthorized());

    Cookie userCookie = testLogin.signInWithCode(user);
    expectForbidden(get(KEYS).cookie(userCookie), "FORBIDDEN");
    expectForbidden(putKey("api-user").cookie(userCookie), "FORBIDDEN");

    Cookie withoutCode = testLogin.signIn(admin);
    expectForbidden(get(KEYS).cookie(withoutCode), "SECOND_FACTOR_REQUIRED");
    expectForbidden(putKey("api-half").cookie(withoutCode), "SECOND_FACTOR_REQUIRED");
  }

  @Test
  void AC16_anAdminListsStatusesAndChangesAKeyWithoutEverGettingTheValue() throws Exception {
    Cookie cookie = testLogin.signInWithCode(admin);

    mockMvc
        .perform(putKey("api-never-returned").cookie(cookie))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value(KEY.name()))
        .andExpect(jsonPath("$.isSet").value(true))
        .andExpect(content().string(not(containsString("api-never-returned"))));
    mockMvc
        .perform(get(KEYS).cookie(cookie))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].name").value(KEY.name()))
        .andExpect(jsonPath("$[0].isSet").value(true))
        .andExpect(jsonPath("$[0].updatedAt").isNotEmpty())
        .andExpect(content().string(not(containsString("api-never-returned"))));
    assertThat(service.requireKeyValue(KEY).value()).isEqualTo("api-never-returned");
  }

  @Test
  void AC17_changingAKeyNeedsACodeFromTheLast10Minutes() throws Exception {
    Cookie oldCode = testLogin.signInWithOldCode(admin, Duration.ofMinutes(10));
    int before = auditRowCount();

    mockMvc.perform(get(KEYS).cookie(oldCode)).andExpect(status().isOk());
    expectForbidden(putKey("api-old-code").cookie(oldCode), "RECENT_CODE_REQUIRED");
    assertThat(auditRowCount()).isEqualTo(before);

    Cookie recentCode = testLogin.signInWithOldCode(admin, Duration.ofMinutes(9));
    mockMvc.perform(putKey("api-recent-code").cookie(recentCode)).andExpect(status().isOk());
  }

  @ParameterizedTest
  @EnumSource(names = {"TOMTOM_API_KEY", "WHAT3WORDS_API_KEY"})
  void A24_AC1_theGeocodingKeysFollowTheSameRules(ExternalServiceKeyName name) throws Exception {
    Cookie oldCode = testLogin.signInWithOldCode(admin, Duration.ofMinutes(10));
    expectForbidden(putKey(name, "made-up-key").cookie(oldCode), "RECENT_CODE_REQUIRED");
    int before = auditRowCount(name);

    Cookie cookie = testLogin.signInWithCode(admin);
    mockMvc.perform(putKey(name, "made-up-key").cookie(cookie)).andExpect(status().isOk());

    assertThat(auditRowCount(name)).isEqualTo(before + 1);
    assertThat(service.requireKeyValue(name).value()).isEqualTo("made-up-key");
    mockMvc
        .perform(get(KEYS).cookie(cookie))
        .andExpect(jsonPath("$[?(@.name == '%s')].isSet", name).value(true))
        .andExpect(content().string(not(containsString("made-up-key"))));
  }

  @Test
  void AC18_theAuditRecordsTheLoggedInAdminWhateverTheRequestSays() throws Exception {
    String body = "{\"value\": \"api-who\", \"adminId\": \"%s\"}".formatted(UUID.randomUUID());

    mockMvc
        .perform(putKeyBody(KEY, body).cookie(testLogin.signInWithCode(admin)))
        .andExpect(status().isOk());

    assertThat(
            configJdbc
                .sql("SELECT admin_id FROM external_service_key_change ORDER BY id DESC LIMIT 1")
                .query(UUID.class)
                .single())
        .isEqualTo(admin.id());
  }

  @Test
  void AC18_theDatabaseRefusesANewAuditRowWithoutAnAdmin() {
    assertThatThrownBy(() ->
            configJdbc
                .sql(
                    "INSERT INTO external_service_key_change (key_name, changed_at)"
                        + " VALUES ('SMTP2GO_API_KEY', now())")
                .update())
        .rootCause()
        .hasMessageContaining("null value in column \"admin_id\"");
  }

  private void assertServiceRefuses() {
    assertThatExceptionOfType(AuthorizationDeniedException.class)
        .isThrownBy(service::listKeyStatuses);
    assertThatExceptionOfType(AuthorizationDeniedException.class)
        .isThrownBy(() -> service.updateKey(KEY, NEW_VALUE));
  }

  private void expectForbidden(MockHttpServletRequestBuilder request, String code)
      throws Exception {
    mockMvc
        .perform(request)
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value(code));
  }

  private static MockHttpServletRequestBuilder putKey(String value) {
    return putKey(KEY, value);
  }

  private static MockHttpServletRequestBuilder putKey(ExternalServiceKeyName name, String value) {
    return putKeyBody(name, "{\"value\": \"" + value + "\"}");
  }

  private static MockHttpServletRequestBuilder putKeyBody(
      ExternalServiceKeyName name, String json) {
    return put(KEYS + "/" + name)
        .contentType(MediaType.APPLICATION_JSON)
        .content(json)
        .with(csrfToken());
  }

  private void updateKey(SecretValue value) throws Exception {
    testLogin.runWithCode(admin, () -> service.updateKey(KEY, value));
  }

  private int auditRowCount() {
    return auditRowCount(KEY);
  }

  private int auditRowCount(ExternalServiceKeyName name) {
    return configJdbc
        .sql("SELECT count(*) FROM external_service_key_change WHERE key_name = ?")
        .param(name.name())
        .query(Integer.class)
        .single();
  }
}
