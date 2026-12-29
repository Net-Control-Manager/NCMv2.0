package com.ncm.app.service.email;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestAdminActions.by;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.IntegrationTest;
import com.ncm.TestAdminActions;
import com.ncm.TestAdmins;
import com.ncm.TestEmailKeys;
import com.ncm.TestLogin;
import com.ncm.app.config.security.AccountName;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Spec A2.7 AC28. In this package because {@link Smtp2GoClient}, which no test may really call, is
 * only seen here.
 */
class AdminOwnerIntegrationTest extends IntegrationTest {

  private static final String ADMINS = "/api/v1/admin/admins";
  private static final String PASSWORD = "admin-password-for-tests";
  private static final String DETAILS = "{\"firstName\": \"Grace\", \"lastName\": \"Hopper\"}";

  private final String ownerEmail = "owner-" + UUID.randomUUID() + "@example.com";

  private final MockMvc mockMvc;
  private final TestAdmins testAdmins;
  private final TestLogin testLogin;
  private final TestEmailKeys testEmailKeys;
  private final TestAdminActions testAdminActions;
  private final JdbcTemplate jdbcTemplate;

  @MockitoBean private Smtp2GoClient smtp2GoClient;

  private AccountName owner;
  private Cookie ownerCookie;
  private Cookie adminCookie;

  @Autowired
  AdminOwnerIntegrationTest(
      MockMvc mockMvc,
      TestAdmins testAdmins,
      TestLogin testLogin,
      TestEmailKeys testEmailKeys,
      TestAdminActions testAdminActions,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.testAdmins = testAdmins;
    this.testLogin = testLogin;
    this.testEmailKeys = testEmailKeys;
    this.testAdminActions = testAdminActions;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void addAnOwnerAndAnAdmin() throws Exception {
    testEmailKeys.set();
    when(smtp2GoClient.send(any(), any())).thenReturn("smtp2go-1");
    owner = testAdmins.addWithCompletedSetup(ownerEmail, PASSWORD);
    makeOwner(owner);
    ownerCookie = testLogin.signInWithCode(owner);
    adminCookie =
        testLogin.signInWithCode(testAdmins.addWithCompletedSetup("admin-" + ownerEmail, PASSWORD));
  }

  @Test
  void AC28_nobodyElseCanChangeAnOwner() throws Exception {
    changeDetails(owner, adminCookie).andExpect(status().isForbidden());
    changeEmail(owner, adminCookie).andExpect(status().isForbidden());

    assertThat(storedOwner("first_name")).isNull();
    assertThat(testAdminActions.on(owner.id())).isEmpty();
    verify(smtp2GoClient, never()).send(any(), any());
  }

  @Test
  void AC28_notEvenAnotherOwner() throws Exception {
    AccountName otherOwner = testAdmins.addWithCompletedSetup("other-" + ownerEmail, PASSWORD);
    makeOwner(otherOwner);
    Cookie otherCookie = testLogin.signInWithCode(otherOwner);

    changeDetails(owner, otherCookie).andExpect(status().isForbidden());
    changeEmail(owner, otherCookie).andExpect(status().isForbidden());
    assertCannotBeRemoved(remove(owner, otherCookie));
  }

  @Test
  void AC28_anOwnerCanNotBeRemovedAtAll() throws Exception {
    assertCannotBeRemoved(remove(owner, adminCookie));
    assertCannotBeRemoved(remove(owner, ownerCookie));

    getOwn(ownerCookie).andExpect(status().isOk());
    assertThat(testAdminActions.on(owner.id())).isEmpty();
  }

  /** So a mistake in the code can't remove one either. */
  @Test
  void AC28_theDatabaseRefusesToRemoveAnOwner() {
    assertThatThrownBy(() ->
            jdbcTemplate.update(
                "UPDATE admin_account SET is_deleted = true WHERE id = ?", owner.id()))
        .rootCause()
        .hasMessageContaining("admin_account_owner_check");
  }

  @Test
  void AC28_ownersChangeTheirOwnAccount() throws Exception {
    changeDetails(owner, ownerCookie)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.firstName").value("Grace"))
        .andExpect(jsonPath("$.isOwner").value(true));
    changeEmail(owner, ownerCookie).andExpect(status().isAccepted());

    assertThat(testAdminActions.on(owner.id()))
        .containsExactly(
            by(owner, "ADMIN_DETAILS_CHANGED"), by(owner, "ADMIN_EMAIL_CHANGE_REQUESTED"));
    assertThat(storedOwner("is_owner")).isEqualTo(true);
  }

  @Test
  void AC28_noEndpointMakesAnOwner() throws Exception {
    String wish = "{\"firstName\": \"A\", \"lastName\": \"B\", \"isOwner\": true, \"owner\": true}";

    AccountName admin = testAdmins.addWithCompletedSetup("wish-" + ownerEmail, PASSWORD);

    send(put(ADMINS + "/" + admin.id()), wish, ownerCookie);
    String invitation = "{\"email\": \"new-%s\", \"isOwner\": true}".formatted(ownerEmail);
    send(post(ADMINS + "/invitations"), invitation, ownerCookie);

    assertThat(
            jdbcTemplate.queryForList(
                "SELECT email FROM admin_account WHERE is_owner AND email LIKE '%' || ?",
                String.class, ownerEmail))
        .containsExactly(ownerEmail);
  }

  /** An account that was loaded before the command ran must not take the right away again. */
  @Test
  void AC28_theCommandInTheDatabaseIsNotUndoneByAChange() throws Exception {
    AccountName admin = testAdmins.addWithCompletedSetup("later-" + ownerEmail, PASSWORD);
    Cookie cookie = testLogin.signInWithCode(admin);
    makeOwner(admin);

    changeDetails(admin, cookie).andExpect(jsonPath("$.isOwner").value(true));

    changeDetails(admin, adminCookie).andExpect(status().isForbidden());
  }

  @Test
  void AC1_anAdminSeesTheirOwnAccount() throws Exception {
    getOwn(ownerCookie)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(owner.id().toString()))
        .andExpect(jsonPath("$.email").value(ownerEmail));
    mockMvc.perform(get(ADMINS + "/own")).andExpect(status().isUnauthorized());
  }

  /** The command in README.md. */
  private void makeOwner(AccountName admin) {
    jdbcTemplate.update("UPDATE admin_account SET is_owner = true WHERE id = ?", admin.id());
  }

  private Object storedOwner(String column) {
    return jdbcTemplate
        .queryForMap("SELECT * FROM admin_account WHERE id = ?", owner.id())
        .get(column);
  }

  private ResultActions getOwn(Cookie as) throws Exception {
    return mockMvc.perform(get(ADMINS + "/own").cookie(as));
  }

  private ResultActions changeDetails(AccountName admin, Cookie as) throws Exception {
    return send(put(ADMINS + "/" + admin.id()), DETAILS, as);
  }

  private ResultActions changeEmail(AccountName admin, Cookie as) throws Exception {
    String body = "{\"newEmail\": \"changed-%s\"}".formatted(ownerEmail);
    return send(post(ADMINS + "/" + admin.id() + "/email-change"), body, as);
  }

  private ResultActions remove(AccountName admin, Cookie as) throws Exception {
    return send(delete(ADMINS + "/" + admin.id()), "", as);
  }

  private ResultActions send(MockHttpServletRequestBuilder request, String json, Cookie as)
      throws Exception {
    return mockMvc.perform(
        request.contentType(MediaType.APPLICATION_JSON).content(json).cookie(as).with(csrfToken()));
  }

  private static void assertCannotBeRemoved(ResultActions response) throws Exception {
    response
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("ADMIN_IS_OWNER"));
  }
}
