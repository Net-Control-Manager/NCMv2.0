package com.ncm.app.service.email;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestAdminActions.by;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.IntegrationTest;
import com.ncm.TestAdminActions;
import com.ncm.TestAdmins;
import com.ncm.TestEmailKeys;
import com.ncm.TestGroups;
import com.ncm.TestLogin;
import com.ncm.TestStations;
import com.ncm.TestUsers;
import com.ncm.app.config.security.AccountName;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * How Admins add managers to any Group (spec A3.7 AC2). In this package because {@link
 * Smtp2GoClient}, which no test may really call, is only seen here.
 */
@ExtendWith(OutputCaptureExtension.class)
class AdminGroupInvitationIntegrationTest extends IntegrationTest {

  private static final int SEND_TIMEOUT_MILLIS = 10_000;

  private final MockMvc mockMvc;
  private final TestGroups testGroups;
  private final TestUsers testUsers;
  private final TestAdmins testAdmins;
  private final TestStations testStations;
  private final TestLogin testLogin;
  private final TestEmailKeys testEmailKeys;
  private final TestAdminActions testAdminActions;
  private final JdbcTemplate jdbcTemplate;
  private final ThreadPoolTaskExecutor applicationTaskExecutor;

  @MockitoBean private Smtp2GoClient smtp2GoClient;

  private AccountName admin;
  private Cookie login;
  private UUID groupId;

  @Autowired
  AdminGroupInvitationIntegrationTest(
      MockMvc mockMvc,
      TestGroups testGroups,
      TestUsers testUsers,
      TestAdmins testAdmins,
      TestStations testStations,
      TestLogin testLogin,
      TestEmailKeys testEmailKeys,
      TestAdminActions testAdminActions,
      JdbcTemplate jdbcTemplate,
      ThreadPoolTaskExecutor applicationTaskExecutor) {
    this.mockMvc = mockMvc;
    this.testGroups = testGroups;
    this.testUsers = testUsers;
    this.testAdmins = testAdmins;
    this.testStations = testStations;
    this.testLogin = testLogin;
    this.testEmailKeys = testEmailKeys;
    this.testAdminActions = testAdminActions;
    this.jdbcTemplate = jdbcTemplate;
    this.applicationTaskExecutor = applicationTaskExecutor;
  }

  /** The Group has no manager, as after the last one deleted their account (spec A3.1 §5.4). */
  @BeforeEach
  void addGroupWithoutManagerAndLogIn() throws Exception {
    testEmailKeys.set();
    when(smtp2GoClient.send(any(), any())).thenReturn("smtp2go-1");
    groupId = testGroups.add("Secret Club");
    admin = testAdmins.addWithCompletedSetup(newAddress(), "password-for-tests");
    login = testLogin.signInWithCode(admin);
  }

  /** Waits for the emails, or the next test would count them as its own. */
  @AfterEach
  void deleteEverything() {
    await()
        .until(() ->
            applicationTaskExecutor.getActiveCount() == 0
                && applicationTaskExecutor.getQueueSize() == 0);
    testGroups.deleteAll();
    testStations.deleteAll();
  }

  @Test
  void AC2_aCallsignMakesItsUserAManagerAtOnceAndTheEmailSaysThatAnAdminDidIt() throws Exception {
    AccountName user = testUsers.add(newAddress(), "password-for-tests");
    testStations.claim(user, testStations.add("W1ABC"));

    invite("{\"callsign\": \" w1abc \"}").andExpect(status().isNoContent());
    invite("{\"callsign\": \"W1ABC\"}")
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("ALREADY_MANAGER"));

    assertThat(
            jdbcTemplate.queryForList(
                "SELECT user_id FROM group_manager WHERE added_by_user_id IS NULL", UUID.class))
        .containsExactly(user.id());
    assertThat(sentEmail().templateKey()).isEqualTo("group-manager-notice-by-admin");
    assertThat(testAdminActions.on(groupId)).containsExactly(by(admin, "GROUP_MANAGER_ADDED"));
    assertThat(testAdminActions.detailsOn(groupId)).containsExactly("User: " + user.id());
  }

  @Test
  void AC2_AC6_anAddressGetsAnInvitationThatWorksAndIsNotInTheRecordOrTheLog(CapturedOutput log)
      throws Exception {
    String address = newAddress();
    AccountName user = testUsers.add(address, "password-for-tests");

    invite("{\"email\": \"%s\"}".formatted(address)).andExpect(status().isNoContent());

    assertThat(sentEmail().templateKey()).isEqualTo("group-invitation");
    assertThat(testAdminActions.on(groupId)).containsExactly(by(admin, "GROUP_MANAGER_INVITED"));
    assertThat(testAdminActions.detailsOn(groupId)).containsOnlyNulls();
    UUID invitation =
        jdbcTemplate.queryForObject(
            "SELECT id FROM group_manager_invitation WHERE invited_by_user_id IS NULL", UUID.class);
    send("/api/v1/account/group-invitations/" + invitation + "/accept", "", testLogin.signIn(user))
        .andExpect(status().isNoContent());
    assertThat(jdbcTemplate.queryForList("SELECT user_id FROM group_manager", UUID.class))
        .containsExactly(user.id());
    assertThat(log.getAll()).doesNotContain(address, "Secret Club");
  }

  @Test
  void AC2_theLimitsOfInvitationsHoldForAnAdminToo() throws Exception {
    String address = newAddress();
    for (int count = 0; count < 3; count++) {
      invite("{\"email\": \"%s\"}".formatted(address)).andExpect(status().isNoContent());
    }

    invite("{\"email\": \"%s\"}".formatted(address))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("TOO_MANY_INVITATIONS"));

    assertThat(testAdminActions.on(groupId)).hasSize(3);
    for (int count = 3; count < 20; count++) {
      invite("{\"email\": \"%s\"}".formatted(newAddress())).andExpect(status().isNoContent());
    }
    invite("{\"email\": \"%s\"}".formatted(newAddress()))
        .andExpect(status().isUnprocessableContent());
  }

  @Test
  void AC2_nothingIsSentForADeletedGroupOrAnUnknownCallsign() throws Exception {
    invite("{\"callsign\": \"W1ZZZ\"}")
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("CALLSIGN_NOT_CLAIMED"));
    testGroups.markDeleted(groupId);
    invite("{\"email\": \"%s\"}".formatted(newAddress())).andExpect(status().isNotFound());

    assertThat(testAdminActions.on(groupId)).isEmpty();
    assertThat(jdbcTemplate.queryForList("SELECT id FROM group_manager_invitation")).isEmpty();
    verifyNoInteractions(smtp2GoClient);
  }

  private OutgoingEmail sentEmail() {
    ArgumentCaptor<OutgoingEmail> sent = ArgumentCaptor.forClass(OutgoingEmail.class);
    verify(smtp2GoClient, timeout(SEND_TIMEOUT_MILLIS)).send(any(), sent.capture());
    return sent.getValue();
  }

  private ResultActions invite(String json) throws Exception {
    return send("/api/v1/admin/groups/" + groupId + "/manager-invitations", json, login);
  }

  private ResultActions send(String path, String json, Cookie cookie) throws Exception {
    return mockMvc.perform(
        post(path)
            .contentType(MediaType.APPLICATION_JSON)
            .content(json)
            .cookie(cookie)
            .with(csrfToken()));
  }

  private static String newAddress() {
    return UUID.randomUUID() + "@example.com";
  }
}
