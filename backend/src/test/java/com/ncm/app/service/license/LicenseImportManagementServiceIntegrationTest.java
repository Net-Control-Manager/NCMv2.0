package com.ncm.app.service.license;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestAdminActions.by;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.FccStandIn;
import com.ncm.IntegrationTest;
import com.ncm.TestAdminActions;
import com.ncm.TestLicenseFile;
import com.ncm.TestLicenses;
import com.ncm.TestLogin;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.service.email.AdminNoticeService;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

class LicenseImportManagementServiceIntegrationTest extends IntegrationTest {

  private static final String STARTED = "FCC_LICENSE_IMPORT_STARTED";

  private final AccountName admin = new AccountName(AccountKind.ADMIN, UUID.randomUUID());

  private final MockMvc mockMvc;
  private final TestLogin testLogin;
  private final TestAdminActions testAdminActions;
  private final TestLicenses testLicenses;

  @MockitoBean private AdminNoticeService adminNoticeService;

  @Autowired
  LicenseImportManagementServiceIntegrationTest(
      MockMvc mockMvc,
      TestLogin testLogin,
      TestAdminActions testAdminActions,
      TestLicenses testLicenses) {
    this.mockMvc = mockMvc;
    this.testLogin = testLogin;
    this.testAdminActions = testAdminActions;
    this.testLicenses = testLicenses;
  }

  @BeforeEach
  @AfterEach
  void deleteLicenses() {
    FccStandIn.reset();
    testLicenses.awaitImportEnd();
    testLicenses.deleteAll();
  }

  @Test
  void AC12_anAdminStartsAnImportAndIsRecorded() throws Exception {
    FccStandIn.serve(FccStandIn.GMRS, TestLicenseFile.gmrs(3));

    startAs(testLogin.signInWithCode(admin)).andExpect(status().isAccepted());

    assertThat(testAdminActions.on(admin.id())).containsExactly(by(admin, STARTED));
    await().untilAsserted(() -> assertThat(testLicenses.countGmrs()).isEqualTo(3));
  }

  @Test
  void AC12_onlyAFullyLoggedInAdminMayStartAnImport() throws Exception {
    AccountName user = new AccountName(AccountKind.USER, UUID.randomUUID());
    FccStandIn.serve(FccStandIn.GMRS, TestLicenseFile.gmrs(3));

    mockMvc
        .perform(post("/api/v1/admin/fcc-license-imports").with(csrfToken()))
        .andExpect(status().isUnauthorized());
    startAs(testLogin.signIn(admin)).andExpect(status().isForbidden());
    startAs(testLogin.signInWithCode(user)).andExpect(status().isForbidden());

    testLicenses.awaitImportEnd();
    assertThat(testLicenses.countGmrs()).isZero();
    assertThat(testAdminActions.on(admin.id())).isEmpty();
  }

  @Test
  void AC13_aSecondImportIsRefusedAndNotRecorded() throws Exception {
    CountDownLatch answer = FccStandIn.hold();
    Cookie cookie = testLogin.signInWithCode(admin);

    startAs(cookie).andExpect(status().isAccepted());
    startAs(cookie)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("IMPORT_RUNNING"));
    answer.countDown();

    assertThat(testAdminActions.on(admin.id())).containsExactly(by(admin, STARTED));
  }

  private ResultActions startAs(Cookie cookie) throws Exception {
    return mockMvc.perform(
        post("/api/v1/admin/fcc-license-imports").cookie(cookie).with(csrfToken()));
  }
}
