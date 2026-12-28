package com.ncm.app.service;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.AuthenticatorApp;
import com.ncm.IntegrationTest;
import com.ncm.TestLogin;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.service.login.TotpService;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

class SessionServiceIntegrationTest extends IntegrationTest {

  private final AccountName user = new AccountName(AccountKind.USER, UUID.randomUUID());
  private final AccountName admin = new AccountName(AccountKind.ADMIN, UUID.randomUUID());

  private final MockMvc mockMvc;
  private final TestLogin testLogin;
  private final TotpService totpService;

  @Autowired
  SessionServiceIntegrationTest(MockMvc mockMvc, TestLogin testLogin, TotpService totpService) {
    this.mockMvc = mockMvc;
    this.testLogin = testLogin;
    this.totpService = totpService;
  }

  @Test
  void AC20_aGuestOwesNothing() throws Exception {
    assertSession(mockMvc.perform(get("/api/v1/session")), "GUEST", "NONE");
  }

  @Test
  void AC20_aUserWithout2faOwesNothing() throws Exception {
    assertSession(sessionOf(testLogin.signIn(user)), "USER", "NONE");
  }

  @Test
  void AC20_aUserWith2faOwesTheCodeUntilItIsGiven() throws Exception {
    turnOnTotp(user);

    assertSession(sessionOf(testLogin.signIn(user)), "USER", "SECOND_FACTOR");
    assertSession(sessionOf(testLogin.signInWithCode(user)), "USER", "NONE");
  }

  @Test
  void AC20_anAdminOwesTheCodeUntilItIsGiven() throws Exception {
    turnOnTotp(admin);

    assertSession(sessionOf(testLogin.signIn(admin)), "ADMIN", "SECOND_FACTOR");
    assertSession(sessionOf(testLogin.signInWithCode(admin)), "ADMIN", "NONE");
  }

  @Test
  void A22_AC2_anAdminWithoutTotpOwesTheSetup() throws Exception {
    assertSession(sessionOf(testLogin.signIn(admin)), "ADMIN", "ADMIN_SETUP");
  }

  private void turnOnTotp(AccountName account) {
    AuthenticatorApp app =
        new AuthenticatorApp(totpService.startSetup(account, "a@example.com").secret());
    totpService.confirmSetup(account, app.code());
  }

  private ResultActions sessionOf(Cookie sessionCookie) throws Exception {
    return mockMvc.perform(get("/api/v1/session").cookie(sessionCookie));
  }

  private static void assertSession(ResultActions response, String visitor, String owedStep)
      throws Exception {
    response
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.visitor").value(visitor))
        .andExpect(jsonPath("$.owedStep").value(owedStep));
  }
}
