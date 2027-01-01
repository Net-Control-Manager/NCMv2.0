package com.ncm.app.service.account;

import static com.ncm.CsrfToken.csrfToken;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.IntegrationTest;
import com.ncm.LeakedPasswordStub;
import com.ncm.TestAdminActions;
import com.ncm.TestAdmins;
import com.ncm.app.config.security.FirstAdminSettings;
import com.ncm.app.dao.account.AdminAccountRepository;
import com.ncm.app.service.login.NewPasswordService;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.web.servlet.MockMvc;

@ExtendWith(OutputCaptureExtension.class)
class FirstAdminServiceIntegrationTest extends IntegrationTest {

  private static final String EMAIL = "first@example.com";
  private static final String PASSWORD = "initial-password-for-tests";

  private final MockMvc mockMvc;
  private final TestAdmins testAdmins;
  private final AdminAccountRepository adminAccountRepository;
  private final AdminAccountService adminAccountService;
  private final TestAdminActions testAdminActions;
  private final NewPasswordService newPasswordService;

  @Autowired
  FirstAdminServiceIntegrationTest(
      MockMvc mockMvc,
      TestAdmins testAdmins,
      AdminAccountRepository adminAccountRepository,
      AdminAccountService adminAccountService,
      TestAdminActions testAdminActions,
      NewPasswordService newPasswordService) {
    this.mockMvc = mockMvc;
    this.testAdmins = testAdmins;
    this.adminAccountRepository = adminAccountRepository;
    this.adminAccountService = adminAccountService;
    this.testAdminActions = testAdminActions;
    this.newPasswordService = newPasswordService;
  }

  /** Other tests, and the start of the test app itself, add Admins too. */
  @BeforeEach
  void removeAllAdmins() {
    adminAccountRepository.deleteAll();
  }

  @Test
  void AC1_createsTheFirstAdminFromTheSettings(CapturedOutput log) throws Exception {
    startWith(" First@Example.com ", PASSWORD);

    assertThat(adminAccountRepository.findAll())
        .singleElement()
        .satisfies(admin -> {
          assertThat(admin.getEmail()).isEqualTo(EMAIL);
          assertThat(admin.getPasswordHash()).startsWith("{bcrypt}");
          assertThat(admin.isOwner()).as("A2.7 AC28").isTrue();
        });
    mockMvc
        .perform(
            post("/api/v1/admin/login")
                .param("email", EMAIL)
                .param("password", PASSWORD)
                .with(csrfToken()))
        .andExpect(status().isNoContent());
    assertThat(log.getAll())
        .contains("Created the first Admin")
        .doesNotContain(PASSWORD)
        .doesNotContainIgnoringCase(EMAIL);
  }

  @Test
  void AC26_theFirstAdminIsRecordedWithoutAnAdminWhoDidIt() {
    startWith(EMAIL, PASSWORD);

    UUID id = adminAccountRepository.findAll().getFirst().getId();
    assertThat(testAdminActions.on(id)).containsExactly("FIRST_ADMIN_CREATED");
  }

  @Test
  void AC1_changesNothingIfAnAdminExists() {
    testAdmins.add("existing@example.com", "another-password-for-tests");

    startWith(EMAIL, PASSWORD);

    assertThat(adminAccountRepository.findAll())
        .singleElement()
        .satisfies(admin -> assertThat(admin.getEmail()).isEqualTo("existing@example.com"));
  }

  @Test
  void AC1_startsWithoutTheSettingsOnceAnAdminExists() {
    testAdmins.add("existing@example.com", "another-password-for-tests");

    startWith("", "");

    assertThat(adminAccountRepository.count()).isEqualTo(1);
  }

  /** The last value is the placeholder in .env.example. */
  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"", " ", "change-me-first-admin"})
  void AC1_refusesAMissingOrPlaceholderPassword(String password) {
    assertRefused(EMAIL, password, "NCM_FIRST_ADMIN_PASSWORD");
  }

  /** The last value is the placeholder in .env.example. */
  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"", " ", "not-an-address", "change-me@example.com"})
  void AC1_refusesAMissingOrPlaceholderEmail(String email) {
    assertRefused(email, PASSWORD, "NCM_FIRST_ADMIN_EMAIL");
  }

  @ParameterizedTest
  @ValueSource(strings = {"too-short", LeakedPasswordStub.LEAKED_PASSWORD})
  void AC1_theInitialPasswordFollowsThePasswordRules(String password) {
    assertRefused(EMAIL, password, "NCM_FIRST_ADMIN_PASSWORD");
  }

  @Test
  void A21_AC21_theSettingsNeverShowTheirValues() {
    assertThat(new FirstAdminSettings(EMAIL, PASSWORD).toString())
        .doesNotContain(EMAIL)
        .doesNotContain(PASSWORD);
  }

  private void assertRefused(String email, String password, String variable) {
    assertThatIllegalStateException()
        .isThrownBy(() -> startWith(email, password))
        .withMessageContaining(variable);
    assertThat(adminAccountRepository.count()).isZero();
  }

  private void startWith(String email, String password) {
    new FirstAdminService(
            new FirstAdminSettings(email, password),
            adminAccountRepository,
            adminAccountService,
            newPasswordService)
        .createIfNoAdminExists();
  }
}
