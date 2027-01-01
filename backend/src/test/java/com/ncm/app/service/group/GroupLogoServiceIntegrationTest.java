package com.ncm.app.service.group;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestAdminActions.by;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.IntegrationTest;
import com.ncm.TestAdminActions;
import com.ncm.TestAdmins;
import com.ncm.TestGroups;
import com.ncm.TestLogin;
import com.ncm.TestUsers;
import com.ncm.WaitingRequests;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.NotFoundException;
import jakarta.servlet.http.Cookie;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** The logo of a Group from its upload to the page (spec A3.2 AC2, AC7, AC8). */
class GroupLogoServiceIntegrationTest extends IntegrationTest {

  private static final InputStream UNREADABLE =
      new InputStream() {
        @Override
        public int read() {
          throw new AssertionError("The file was read.");
        }
      };

  private final MockMvc mockMvc;
  private final GroupLogoService groupLogoService;
  private final LogoQueue logoQueue;
  private final GroupRecordService groupRecordService;
  private final TestGroups testGroups;
  private final TestUsers testUsers;
  private final TestAdmins testAdmins;
  private final TestLogin testLogin;
  private final TestAdminActions testAdminActions;
  private final WaitingRequests waitingRequests;
  private final JdbcTemplate jdbcTemplate;
  private AccountName manager;
  private Cookie login;
  private UUID groupId;

  @Autowired
  GroupLogoServiceIntegrationTest(
      MockMvc mockMvc,
      GroupLogoService groupLogoService,
      LogoQueue logoQueue,
      GroupRecordService groupRecordService,
      TestGroups testGroups,
      TestUsers testUsers,
      TestAdmins testAdmins,
      TestLogin testLogin,
      TestAdminActions testAdminActions,
      WaitingRequests waitingRequests,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.groupLogoService = groupLogoService;
    this.logoQueue = logoQueue;
    this.groupRecordService = groupRecordService;
    this.testGroups = testGroups;
    this.testUsers = testUsers;
    this.testAdmins = testAdmins;
    this.testLogin = testLogin;
    this.testAdminActions = testAdminActions;
    this.waitingRequests = waitingRequests;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void addGroup() throws Exception {
    manager = addUser();
    login = testLogin.signIn(manager);
    groupId = testGroups.add("Test Club");
    testGroups.addManager(groupId, manager);
  }

  @AfterEach
  void deleteGroups() {
    testGroups.deleteAll();
  }

  @Test
  void AC7_aManagerUploadsALogoAndReplacesIt() throws Exception {
    getLogo(login).andExpect(status().isNotFound());

    upload(login, jpeg(400, 200)).andExpect(status().isNoContent());
    assertLogoSize(100, 50);

    upload(login, jpeg(200, 400)).andExpect(status().isNoContent());
    assertLogoSize(50, 100);
  }

  @Test
  void AC2_theListSaysWhichGroupsHaveALogo() throws Exception {
    testGroups.addManager(testGroups.add("Without"), manager);
    upload(login, jpeg(10, 10)).andExpect(status().isNoContent());

    mockMvc
        .perform(get("/api/v1/groups").cookie(login))
        .andExpect(jsonPath("$[0].name").value("Test Club"))
        .andExpect(jsonPath("$[0].logoVersion").isNotEmpty())
        .andExpect(jsonPath("$[1].logoVersion").isEmpty());
  }

  @Test
  void AC8_aRefusedLogoLeavesTheGroupAndItsLogoAsTheyWere() throws Exception {
    upload(login, jpeg(10, 10)).andExpect(status().isNoContent());

    upload(login, "<svg onload=\"alert(1)\"/>".getBytes())
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("LOGO_UNREADABLE"));

    assertLogoSize(10, 10);
  }

  @Test
  void AC7_someoneWhoIsNoManagerNeitherReadsNorChangesALogo() throws Exception {
    upload(login, jpeg(10, 10)).andExpect(status().isNoContent());
    Cookie other = testLogin.signIn(addUser());
    Cookie admin = testLogin.signInWithCode(addAdmin());

    getLogo(other).andExpect(status().isNotFound());
    upload(other, jpeg(20, 20)).andExpect(status().isNotFound());
    getLogo(admin).andExpect(status().isForbidden());
    upload(admin, jpeg(20, 20)).andExpect(status().isForbidden());
    mockMvc.perform(get(path())).andExpect(status().isUnauthorized());

    assertLogoSize(10, 10);
  }

  /** So nobody can keep NCM busy with files for Groups that they don't manage. */
  @Test
  void AC7_theFileIsNotReadBeforeTheAccessCheck() throws Exception {
    AccountName other = addUser();

    assertThatThrownBy(() ->
            testLogin.runWithCode(
                other, () -> groupLogoService.changeLogo(groupId, UNREADABLE, null)))
        .isInstanceOf(NotFoundException.class);
  }

  /** So that files don't pile up in memory. */
  @Test
  void AC7_aFileThatHasToWaitTooLongIsRefusedWithoutReadingIt() throws Exception {
    CountDownLatch started = new CountDownLatch(1);
    CompletableFuture<Void> finished = new CompletableFuture<>();
    CompletableFuture<byte[]> other =
        CompletableFuture.supplyAsync(() ->
            logoQueue.makeInTurn(() -> {
              started.countDown();
              finished.join();
              return new byte[0];
            }));
    started.await();

    try {
      assertThatThrownBy(() ->
              testLogin.runWithCode(
                  manager, () -> groupLogoService.changeLogo(groupId, UNREADABLE, null)))
          .isInstanceOf(BusinessRuleException.class)
          .hasMessage("NCM is busy with other logos. Try again in a moment.");
    } finally {
      finished.complete(null);
    }
    other.join();

    upload(login, jpeg(10, 10)).andExpect(status().isNoContent());
  }

  /** Each of them saw a Group without a logo, so the others must not replace the first one. */
  @Test
  void AC7_A33_AC6_ofSeveralFirstUploadsAtOnceOneSucceeds() {
    List<Integer> answers =
        waitingRequests.sendAtOnce(
            () -> upload(login, jpeg(10, 10), null),
            () -> upload(login, jpeg(20, 20), null),
            () -> upload(login, jpeg(30, 30), null));

    assertThat(answers).containsExactlyInAnyOrder(204, 409, 409);
  }

  @Test
  void A33_AC6_aLogoThatSomeoneElseReplacedOrRemovedIsNotOverwritten() throws Exception {
    upload(login, jpeg(10, 10)).andExpect(status().isNoContent());
    UUID seen = logoVersion();
    upload(login, jpeg(20, 20)).andExpect(status().isNoContent());

    upload(login, jpeg(30, 30), seen)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("CONFLICT"));
    upload(login, jpeg(30, 30), null).andExpect(status().isConflict());
    remove(login, seen).andExpect(status().isConflict());
    assertLogoSize(20, 20);

    UUID current = logoVersion();
    remove(login, current).andExpect(status().isNoContent());
    remove(login, current).andExpect(status().isConflict());
    upload(login, jpeg(30, 30), current).andExpect(status().isConflict());
    getLogo(login).andExpect(status().isNotFound());
  }

  /** If the first answer got lost, the same file can be sent once more. */
  @Test
  void A33_AC6_theSameLogoAgainIsNoConflictAndChangesNothing() throws Exception {
    upload(login, jpeg(10, 10), null).andExpect(status().isNoContent());
    UUID first = logoVersion();

    upload(login, jpeg(10, 10), null).andExpect(status().isNoContent());

    assertThat(logoVersion()).isEqualTo(first);
  }

  @Test
  void A33_AC2_aRemovedLogoIsGoneAndTheNextOneHasAnotherVersion() throws Exception {
    upload(login, jpeg(10, 10)).andExpect(status().isNoContent());
    UUID first = logoVersion();
    mockMvc
        .perform(get("/api/v1/groups/" + groupId).cookie(login))
        .andExpect(jsonPath("$.logoVersion").value(first.toString()));

    remove(login, first).andExpect(status().isNoContent());
    mockMvc
        .perform(get("/api/v1/groups/" + groupId).cookie(login))
        .andExpect(jsonPath("$.logoVersion").isEmpty());

    upload(login, jpeg(10, 10)).andExpect(status().isNoContent());
    assertThat(logoVersion()).isNotEqualTo(first);
  }

  /** The address with the version is a new one, but browsers still must not store the picture. */
  @Test
  void A33_AC2_aLogoIsNeverStoredByBrowsers() throws Exception {
    upload(login, jpeg(10, 10)).andExpect(status().isNoContent());

    mockMvc
        .perform(get(path()).param("version", logoVersion().toString()).cookie(login))
        .andExpect(status().isOk())
        .andExpect(header().string("Cache-Control", containsString("no-store")));
  }

  /** An upload can take seconds. */
  @Test
  void A33_AC8_aManagerWhoWasRemovedDuringTheUploadChangesNothing() {
    List<Integer> answers =
        waitingRequests.sendDuring(
            () -> jdbcTemplate.update("DELETE FROM group_manager"),
            () -> upload(login, jpeg(10, 10), null));

    assertThat(answers).containsExactly(404);
    assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM group_logo", Integer.class))
        .isZero();
  }

  /** Someone deleted it while the picture was being reduced. */
  @Test
  void AC7_aDeletedGroupGetsNoLogo() {
    testGroups.markDeleted(groupId);

    assertThatThrownBy(() -> groupRecordService.saveLogo(groupId, new byte[] {1}, null))
        .isInstanceOf(NotFoundException.class);

    assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM group_logo", Integer.class))
        .isZero();
  }

  @Test
  void A27_AC12_anAdminWhoChangesALogoForAUserIsRecorded() throws Exception {
    AccountName admin = addAdmin();
    Cookie cookie = testLogin.impersonate(admin, manager, Duration.ZERO, Duration.ZERO);

    upload(cookie, jpeg(10, 10)).andExpect(status().isNoContent());
    remove(cookie, logoVersion()).andExpect(status().isNoContent());

    assertThat(testAdminActions.detailsOn(manager.id()))
        .containsExactly("Group's logo changed: " + groupId, "Group's logo removed: " + groupId);
    assertThat(testAdminActions.on(manager.id()))
        .containsOnly(by(admin, "USER_CHANGED_WHILE_IMPERSONATED"));
  }

  private String path() {
    return "/api/v1/groups/" + groupId + "/logo";
  }

  private ResultActions getLogo(Cookie cookie) throws Exception {
    return mockMvc.perform(get(path()).cookie(cookie));
  }

  /** In place of the current one. */
  private ResultActions upload(Cookie cookie, byte[] file) throws Exception {
    return upload(cookie, file, logoVersion());
  }

  /**
   * @param seenVersion null if there was no logo
   */
  private ResultActions upload(Cookie cookie, byte[] file, UUID seenVersion) throws Exception {
    MockHttpServletRequestBuilder request = put(path());
    if (seenVersion != null) {
      request.param("version", seenVersion.toString());
    }
    return mockMvc.perform(
        request
            .cookie(cookie)
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .content(file)
            .with(csrfToken()));
  }

  private ResultActions remove(Cookie cookie, UUID seenVersion) throws Exception {
    return mockMvc.perform(
        delete(path()).param("version", seenVersion.toString()).cookie(cookie).with(csrfToken()));
  }

  /** Null if there is no logo. */
  private UUID logoVersion() {
    return jdbcTemplate.queryForList("SELECT version FROM group_logo", UUID.class).stream()
        .findFirst()
        .orElse(null);
  }

  /** Whatever was uploaded, it comes back as a PNG. */
  private void assertLogoSize(int width, int height) throws Exception {
    byte[] logo =
        getLogo(login)
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.IMAGE_PNG))
            .andReturn()
            .getResponse()
            .getContentAsByteArray();
    assertThat(logo).startsWith(0x89, 'P', 'N', 'G');
    BufferedImage picture = ImageIO.read(new ByteArrayInputStream(logo));
    assertThat(picture.getWidth()).isEqualTo(width);
    assertThat(picture.getHeight()).isEqualTo(height);
  }

  private static byte[] jpeg(int width, int height) throws IOException {
    ByteArrayOutputStream file = new ByteArrayOutputStream();
    ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "jpg", file);
    return file.toByteArray();
  }

  private AccountName addAdmin() {
    return testAdmins.add(UUID.randomUUID() + "@example.com", "password-for-tests");
  }

  private AccountName addUser() {
    return testUsers.add(UUID.randomUUID() + "@example.com", "password-for-tests");
  }
}
