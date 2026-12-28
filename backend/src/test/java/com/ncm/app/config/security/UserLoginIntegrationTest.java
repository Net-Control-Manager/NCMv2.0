package com.ncm.app.config.security;

import static com.ncm.CsrfToken.csrfToken;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.IntegrationTest;
import com.ncm.TestAdmins;
import com.ncm.TestLogin;
import com.ncm.TestUsers;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

class UserLoginIntegrationTest extends IntegrationTest {

  private static final String LOGIN = "/api/v1/login";
  private static final String ADMIN_LOGIN = "/api/v1/admin/login";
  private static final String PASSWORD = "user-password-for-tests";
  private static final String ADMIN_PASSWORD = "admin-password-for-tests";
  private static final String ADDRESS = "192.0.2.1";
  private static final String OTHER_ADDRESS = "192.0.2.2";

  private final String email = UUID.randomUUID() + "@example.com";

  private final MockMvc mockMvc;
  private final TestUsers testUsers;
  private final TestAdmins testAdmins;
  private final TestLogin testLogin;

  private AccountName user;

  @Autowired
  UserLoginIntegrationTest(
      MockMvc mockMvc, TestUsers testUsers, TestAdmins testAdmins, TestLogin testLogin) {
    this.mockMvc = mockMvc;
    this.testUsers = testUsers;
    this.testAdmins = testAdmins;
    this.testLogin = testLogin;
  }

  @BeforeEach
  void addUser() {
    user = testUsers.add(email, PASSWORD);
  }

  @Test
  void AC11_aUserLogsInWithEmailAndPasswordAndLogsOut() throws Exception {
    Cookie cookie = sessionCookie(logIn(LOGIN, " " + email.toUpperCase() + " ", PASSWORD));
    assertVisitor(cookie, "USER");

    mockMvc
        .perform(post("/api/v1/logout").cookie(cookie).with(csrfToken()))
        .andExpect(status().isNoContent());
    assertVisitor(cookie, "GUEST");
  }

  @Test
  void AC11_everyRefusedLoginGetsTheSameAnswer() throws Exception {
    String wrongPassword = refusal(logIn(LOGIN, email, "wrong"));
    String unknownAddress = refusal(logIn(LOGIN, "no-" + email, PASSWORD));
    testUsers.suspend(user);
    String suspended = refusal(logIn(LOGIN, email, PASSWORD));
    String deletedEmail = "deleted-" + email;
    testUsers.delete(testUsers.add(deletedEmail, PASSWORD));
    String deleted = refusal(logIn(LOGIN, deletedEmail, PASSWORD));

    assertThat(wrongPassword).isEqualTo(unknownAddress).isEqualTo(suspended).isEqualTo(deleted);
  }

  @Test
  void AC3_withTheSameEmailNeitherPasswordOpensTheOtherAccount() throws Exception {
    testAdmins.add(email, ADMIN_PASSWORD);

    refusal(logIn(LOGIN, email, ADMIN_PASSWORD));
    refusal(logIn(ADMIN_LOGIN, email, PASSWORD));

    assertVisitor(sessionCookie(logIn(LOGIN, email, PASSWORD)), "USER");
    assertVisitor(sessionCookie(logIn(ADMIN_LOGIN, email, ADMIN_PASSWORD)), "ADMIN");
  }

  @Test
  void AC4_theLoginAnswersAnAdminsEmailLikeAnUnknownOne() throws Exception {
    String adminEmail = "admin-" + email;
    testAdmins.add(adminEmail, ADMIN_PASSWORD);

    String adminAddress = refusal(logIn(LOGIN, adminEmail, ADMIN_PASSWORD));
    String unknownAddress = refusal(logIn(LOGIN, "no-" + email, ADMIN_PASSWORD));

    assertThat(adminAddress).isEqualTo(unknownAddress);
  }

  @Test
  void AC4_loggingInAsAUserEndsAnAdminsSessionInThatBrowser() throws Exception {
    Cookie adminCookie = testLogin.signInWithCode(testAdmins.add(email, ADMIN_PASSWORD));

    Cookie userCookie =
        sessionCookie(
            mockMvc.perform(loginRequest(LOGIN, email, PASSWORD, ADDRESS).cookie(adminCookie)));

    assertVisitor(adminCookie, "GUEST");
    assertVisitor(userCookie, "USER");
  }

  @Test
  void A21_AC3_theLoginNeedsACsrfToken() throws Exception {
    mockMvc
        .perform(post(LOGIN).param("email", email).param("password", PASSWORD))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("CSRF_TOKEN_INVALID"));
  }

  @Test
  void A21_AC14_after5WrongPasswordsOnlyThatAccountIsRefusedFromThatAddress() throws Exception {
    testAdmins.add(email, ADMIN_PASSWORD);
    for (int i = 0; i < 5; i++) {
      refusal(logIn(LOGIN, email, "wrong"));
    }

    logIn(LOGIN, email, PASSWORD)
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("LOGIN_PAUSED"));
    logIn(LOGIN, email, PASSWORD, OTHER_ADDRESS).andExpect(status().isNoContent());
    logIn(ADMIN_LOGIN, email, ADMIN_PASSWORD).andExpect(status().isNoContent());
  }

  private ResultActions logIn(String path, String emailAsTyped, String password) throws Exception {
    return logIn(path, emailAsTyped, password, ADDRESS);
  }

  private ResultActions logIn(String path, String emailAsTyped, String password, String address)
      throws Exception {
    return mockMvc.perform(loginRequest(path, emailAsTyped, password, address));
  }

  private static MockHttpServletRequestBuilder loginRequest(
      String path, String emailAsTyped, String password, String address) {
    return post(path)
        .remoteAddress(address)
        .param("email", emailAsTyped)
        .param("password", password)
        .with(csrfToken());
  }

  private static String refusal(ResultActions response) throws Exception {
    return response
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("PASSWORD_WRONG"))
        .andReturn()
        .getResponse()
        .getContentAsString();
  }

  private static Cookie sessionCookie(ResultActions response) throws Exception {
    return response
        .andExpect(status().isNoContent())
        .andReturn()
        .getResponse()
        .getCookie(TestLogin.SESSION_COOKIE);
  }

  private void assertVisitor(Cookie cookie, String visitor) throws Exception {
    mockMvc
        .perform(get("/api/v1/session").cookie(cookie))
        .andExpect(jsonPath("$.visitor").value(visitor));
  }
}
