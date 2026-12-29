package com.ncm.app.service.systemstatus;

import static com.ncm.CsrfToken.csrfToken;
import static com.ncm.TestAdminActions.by;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.IntegrationTest;
import com.ncm.TestAdminActions;
import com.ncm.TestLogin;
import com.ncm.TestSystemErrors;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dto.systemstatus.SystemErrorKind;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.UnexpectedErrorEvent;
import com.ncm.app.model.systemstatus.SystemErrorOccurrence;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

class SystemErrorServiceIntegrationTest extends IntegrationTest {

  private static final String ERRORS = "/api/v1/admin/system-errors/";
  private static final SystemErrorKind KIND = SystemErrorKind.STATION_UPDATE_FAILED;

  private final AccountName admin = new AccountName(AccountKind.ADMIN, UUID.randomUUID());

  private final MockMvc mockMvc;
  private final TestLogin testLogin;
  private final TestSystemErrors testSystemErrors;
  private final TestAdminActions testAdminActions;
  private final SystemErrorRecorder recorder;
  private final SystemErrorService service;
  private final ApplicationEventPublisher eventPublisher;
  private final TransactionTemplate transactionTemplate;
  private final JdbcTemplate jdbcTemplate;
  private final ThreadPoolTaskScheduler taskScheduler;

  private Cookie cookie;

  @Autowired
  SystemErrorServiceIntegrationTest(
      MockMvc mockMvc,
      TestLogin testLogin,
      TestSystemErrors testSystemErrors,
      TestAdminActions testAdminActions,
      SystemErrorRecorder recorder,
      SystemErrorService service,
      ApplicationEventPublisher eventPublisher,
      TransactionTemplate transactionTemplate,
      JdbcTemplate jdbcTemplate,
      ThreadPoolTaskScheduler taskScheduler) {
    this.mockMvc = mockMvc;
    this.testLogin = testLogin;
    this.testSystemErrors = testSystemErrors;
    this.testAdminActions = testAdminActions;
    this.recorder = recorder;
    this.service = service;
    this.eventPublisher = eventPublisher;
    this.transactionTemplate = transactionTemplate;
    this.jdbcTemplate = jdbcTemplate;
    this.taskScheduler = taskScheduler;
  }

  @BeforeEach
  void logInAnAdmin() throws Exception {
    testSystemErrors.deleteAll();
    cookie = testLogin.signInWithCode(admin);
  }

  @AfterEach
  void deleteErrors() {
    testSystemErrors.deleteAll();
  }

  @Test
  void AC22_aRepeatedErrorIsCountedAndKeepsTheLastDetail() throws Exception {
    recorder.recordError(KIND, "W1TST", "first");
    recorder.recordError(KIND, "W1TST", "second");
    recorder.recordError(KIND, "W2TST", "another Station");
    recorder.recordError(SystemErrorKind.LICENSE_UNUSABLE, "W1TST", "another kind");
    recorder.storeWaitingErrors();

    search(cookie, "w1tst", ", \"kind\": \"STATION_UPDATE_FAILED\"", "")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.page.totalElements").value(1))
        .andExpect(jsonPath("$.content[0].subject").value("W1TST"))
        .andExpect(jsonPath("$.content[0].occurrences").value(2))
        .andExpect(jsonPath("$.content[0].isSolved").value(false));
    mockMvc
        .perform(get(ERRORS + idOf("W2TST")).cookie(cookie))
        .andExpect(jsonPath("$.detail").value("another Station"))
        .andExpect(jsonPath("$.firstAt").isNotEmpty());
    assertThat(testSystemErrors.about("W1TST"))
        .containsExactly("LICENSE_UNUSABLE: another kind", "STATION_UPDATE_FAILED: second");
  }

  /** Two threads that store the same new error at once, as two servers would. */
  @Test
  void AC22_errorsAtTheSameMomentAreAllCounted() {
    SystemErrorOccurrence occurrence =
        new SystemErrorOccurrence(KIND.name(), "W1TST", "reason", Instant.now());
    try (ExecutorService threads = Executors.newFixedThreadPool(4)) {
      IntStream.range(0, 40)
          .forEach(index ->
              threads.execute(() -> service.addOccurrences(List.of(occurrence, occurrence))));
    }

    assertThat(occurrencesOf("W1TST")).isEqualTo(80);
  }

  @Test
  void AC22_anErrorInWorkThatIsRolledBackIsKept() {
    assertThatThrownBy(() ->
            transactionTemplate.executeWithoutResult(status -> {
              recorder.recordError(KIND, "W1TST", "reason");
              throw new IllegalStateException("The work failed");
            }))
        .hasMessage("The work failed");

    assertThat(testSystemErrors.about("W1TST")).hasSize(1);
  }

  @Test
  void AC21_AC22_anUnexpectedErrorHasItsIdAndPlaceButNotItsMessage() {
    UUID errorId = UUID.randomUUID();
    Exception exception = new IllegalStateException("ada@example.com");

    eventPublisher.publishEvent(new UnexpectedErrorEvent(errorId, exception));

    String place =
        "IllegalStateException in SystemErrorServiceIntegrationTest"
            + ".AC21_AC22_anUnexpectedErrorHasItsIdAndPlaceButNotItsMessage";
    assertThat(testSystemErrors.about(place))
        .singleElement()
        .asString()
        .startsWith("UNEXPECTED_ERROR: Error ID: " + errorId)
        .contains("java.lang.IllegalStateException\n\tat com.ncm.")
        .doesNotContain("ada@");
  }

  @Test
  void AC22_aFailedJobOfTheAppIsRecorded() {
    taskScheduler.schedule(
        () -> {
          throw new UnsupportedOperationException();
        },
        Instant.now());

    await().until(() -> !testSystemErrors.all().isEmpty());
    assertThat(testSystemErrors.all())
        .singleElement()
        .asString()
        .contains("Error ID: ", "UnsupportedOperationException");
  }

  @Test
  void AC22_aRefusalIsNoUnexpectedError() {
    recorder.recordIfUnexpected(new BusinessRuleException("CODE", "Refused."));
    recorder.recordIfUnexpected(new IllegalArgumentException());
    recorder.storeWaitingErrors();

    assertThat(jdbcTemplate.queryForList("SELECT subject FROM system_error", String.class))
        .singleElement()
        .asString()
        .startsWith("IllegalArgumentException in ");
  }

  @Test
  void AC22_aSolvedErrorReopensIfItHappensAgain() throws Exception {
    recorder.recordError(KIND, "W1TST", "reason");
    recorder.storeWaitingErrors();
    long id = idOf("W1TST");

    solve(cookie, id).andExpect(status().isNoContent());

    search(cookie, "", ", \"isSolved\": false", "")
        .andExpect(jsonPath("$.page.totalElements").value(0));
    search(cookie, "", ", \"isSolved\": true", "")
        .andExpect(jsonPath("$.content[0].isSolved").value(true));

    recorder.recordError(KIND, "W1TST", "reason");
    recorder.storeWaitingErrors();
    search(cookie, "", ", \"isSolved\": false", "")
        .andExpect(jsonPath("$.content[0].id").value(id))
        .andExpect(jsonPath("$.content[0].occurrences").value(2));
  }

  @Test
  void AC3_solvingIsRecordedOnceWithTheAdmin() throws Exception {
    recorder.recordError(KIND, "W1TST", "reason");
    recorder.storeWaitingErrors();
    long id = idOf("W1TST");

    solve(cookie, id).andExpect(status().isNoContent());
    solve(cookie, id).andExpect(status().isNotFound());

    assertThat(testAdminActions.on(Long.toString(id)))
        .containsExactly(by(admin, "SYSTEM_ERROR_SOLVED"));
  }

  @Test
  void AC3_solvingNeedsACodeFromTheLast10Minutes() throws Exception {
    recorder.recordError(KIND, "W1TST", "reason");
    recorder.storeWaitingErrors();
    Cookie oldCode = testLogin.signInWithOldCode(admin, Duration.ofMinutes(11));

    solve(oldCode, idOf("W1TST"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("RECENT_CODE_REQUIRED"));

    search(oldCode, "", ", \"isSolved\": false", "")
        .andExpect(jsonPath("$.page.totalElements").value(1));
  }

  @Test
  void AC23_theLatestErrorsComeFirst() throws Exception {
    recorder.recordError(KIND, "W1TST", "reason");
    recorder.recordError(KIND, "W2TST", "reason");
    recorder.recordError(KIND, "W1TST", "reason");
    recorder.storeWaitingErrors();

    search(cookie, "", ", \"isSolved\": false", "?size=1&sort=lastAt,desc")
        .andExpect(jsonPath("$.page.totalElements").value(2))
        .andExpect(jsonPath("$.content[0].subject").value("W1TST"));
  }

  @ParameterizedTest
  @EnumSource(AccountKind.class)
  void AC3_onlyAdminsWithTheirCodeSeeErrors(AccountKind kind) throws Exception {
    AccountName account = new AccountName(kind, UUID.randomUUID());
    Cookie caller =
        kind == AccountKind.ADMIN ? testLogin.signIn(account) : testLogin.signInWithCode(account);

    search(caller, "", "", "").andExpect(status().isForbidden());
    mockMvc.perform(get(ERRORS + 1).cookie(caller)).andExpect(status().isForbidden());
    solve(caller, 1).andExpect(status().isForbidden());
  }

  private long idOf(String subject) {
    return jdbcTemplate.queryForObject(
        "SELECT id FROM system_error WHERE subject = ?", Long.class, subject);
  }

  private int occurrencesOf(String subject) {
    return jdbcTemplate.queryForObject(
        "SELECT occurrences FROM system_error WHERE subject = ?", Integer.class, subject);
  }

  private ResultActions solve(Cookie caller, long id) throws Exception {
    return mockMvc.perform(post(ERRORS + id + "/solve").cookie(caller).with(csrfToken()));
  }

  private ResultActions search(Cookie caller, String text, String filters, String query)
      throws Exception {
    return mockMvc.perform(
        post(ERRORS + "search" + query)
            .cookie(caller)
            .with(csrfToken())
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"text\": \"" + text + "\"" + filters + "}"));
  }
}
