package com.ncm.app.service.systemstatus;

import static com.ncm.CsrfToken.csrfToken;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.util.Throwables.getStackTrace;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.ncm.IntegrationTest;
import com.ncm.TestLogin;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.account.UserAccountRepository;
import com.ncm.app.exception.GlobalExceptionHandler;
import com.ncm.app.model.account.UserAccount;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.context.request.ServletWebRequest;

@Slf4j
@ExtendWith(OutputCaptureExtension.class)
class SystemLogServiceIntegrationTest extends IntegrationTest {

  private static final String LINES = "/api/v1/admin/system-log-lines/";

  /** In the lines of one test, and in no others. */
  private final String marker = UUID.randomUUID().toString();

  private final MockMvc mockMvc;
  private final TestLogin testLogin;
  private final SystemLogWriter writer;
  private final SystemLogService service;
  private final UserAccountRepository userAccountRepository;
  private final JdbcTemplate jdbcTemplate;

  private Cookie admin;

  @Autowired
  SystemLogServiceIntegrationTest(
      MockMvc mockMvc,
      TestLogin testLogin,
      SystemLogWriter writer,
      SystemLogService service,
      UserAccountRepository userAccountRepository,
      JdbcTemplate jdbcTemplate) {
    this.mockMvc = mockMvc;
    this.testLogin = testLogin;
    this.writer = writer;
    this.service = service;
    this.userAccountRepository = userAccountRepository;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void logInAnAdmin() throws Exception {
    admin = testLogin.signInWithCode(new AccountName(AccountKind.ADMIN, UUID.randomUUID()));
  }

  /** Earlier tests can leave so many lines waiting that those of this test would be lost. */
  @BeforeEach
  void storeWhatEarlierTestsLeft() {
    writer.storeWaitingLines();
  }

  @Test
  void AC20_anAdminSeesNcmsLinesWithLevelTimeSourceAndText() throws Exception {
    log.info("First {}\nwith more", marker);
    log.warn("Second {}", marker);
    log.debug("Not stored {}", marker);
    writer.storeWaitingLines();

    String json =
        search(admin, marker.toUpperCase(), "", "?sort=loggedAt,desc")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.page.totalElements").value(2))
            .andExpect(jsonPath("$.content[0].firstLine").value("Second " + marker))
            .andExpect(jsonPath("$.content[0].level").value("WARN"))
            .andExpect(jsonPath("$.content[0].source").value(getClass().getName()))
            .andExpect(jsonPath("$.content[0].loggedAt").isNotEmpty())
            .andExpect(jsonPath("$.content[1].firstLine").value("First " + marker))
            .andReturn()
            .getResponse()
            .getContentAsString();
    Integer firstId = JsonPath.read(json, "$.content[1].id");

    mockMvc
        .perform(get(LINES + firstId).cookie(admin))
        .andExpect(jsonPath("$.text").value("First " + marker + "\nwith more"));
  }

  @Test
  void AC20_linesCanBeFilteredByLevel() throws Exception {
    log.info("One {}", marker);
    log.error("Two {}", marker);
    writer.storeWaitingLines();

    search(admin, marker, ", \"level\": \"ERROR\"", "")
        .andExpect(jsonPath("$.page.totalElements").value(1))
        .andExpect(jsonPath("$.content[0].firstLine").value("Two " + marker));
    search(admin, marker, ", \"level\": \"NOISE\"", "").andExpect(status().isBadRequest());
  }

  @Test
  void AC20_aLineThatIsGoneIsNotFound() throws Exception {
    mockMvc.perform(get(LINES + 0).cookie(admin)).andExpect(status().isNotFound());
  }

  @ParameterizedTest
  @EnumSource(AccountKind.class)
  void AC3_onlyAdminsWithTheirCodeReadTheLog(AccountKind kind) throws Exception {
    AccountName account = new AccountName(kind, UUID.randomUUID());
    Cookie caller =
        kind == AccountKind.ADMIN ? testLogin.signIn(account) : testLogin.signInWithCode(account);

    search(caller, "", "", "").andExpect(status().isForbidden());
    mockMvc.perform(get(LINES + 1).cookie(caller)).andExpect(status().isForbidden());
  }

  @Test
  void AC20_onlyLinesOlderThan90DaysAreDeleted() {
    addLineFrom(SystemLogService.RETENTION.plusMinutes(1), "old");
    addLineFrom(SystemLogService.RETENTION.minusMinutes(1), "recent");

    service.deleteExpiredLines();

    assertThat(textsWith(marker)).containsExactly("recent " + marker);
  }

  /** The driver's message quotes the address, and Hibernate logs it. */
  @Test
  void AC21_theAddressInAnErrorOfTheDatabaseIsNotStored(CapturedOutput output) {
    String email = marker + "@example.com";
    userAccountRepository.saveAndFlush(new UserAccount(email, "hash", null));
    long linesOfHibernate = linesFrom("org.hibernate");

    assertThatThrownBy(
            () -> userAccountRepository.saveAndFlush(new UserAccount(email, "hash", null)))
        .isInstanceOfSatisfying(
            DataIntegrityViolationException.class,
            exception -> {
              assertThat(getStackTrace(exception)).doesNotContain(email);
              log.error("A failure {}", "with an exception", exception);
            });
    assertThat(output.getAll()).doesNotContain(email);
    log.error("A failure {}", "with an exception", new DataIntegrityViolationException(email));
    writer.storeWaitingLines();

    assertThat(linesFrom("org.hibernate")).isGreaterThan(linesOfHibernate);
    assertThat(textsWith("A failure with an exception"))
        .isNotEmpty()
        .allSatisfy(text -> assertThat(text).contains("DataIntegrityViolationException", "\tat "));
    assertThat(textsWith(marker)).isEmpty();
  }

  /** Spring's base classes log with the name of the class of NCM that extends them. */
  @Test
  void AC21_theTextOfALibraryIsNotStored() throws Exception {
    LoggerFactory.getLogger("com.example.library").warn("{}", marker);
    letSpringQuoteAMessageInOurName();
    writer.storeWaitingLines();

    assertThat(textsWith(marker)).isEmpty();
    search(admin, GlobalExceptionHandler.class.getName(), "", "?sort=loggedAt,desc")
        .andExpect(jsonPath("$.content[0].firstLine").value(SystemLogAppender.TEXT_OF_A_LIBRARY));
  }

  private void letSpringQuoteAMessageInOurName() throws Exception {
    MockHttpServletResponse response = new MockHttpServletResponse();
    response.setCommitted(true);
    new GlobalExceptionHandler(false, event -> {})
        .handleException(
            new HttpMessageNotReadableException(marker, new MockHttpInputMessage(new byte[0])),
            new ServletWebRequest(new MockHttpServletRequest(), response));
  }

  private void addLineFrom(Duration age, String text) {
    jdbcTemplate.update(
        "INSERT INTO system_log (logged_at, level, source, text)"
            + " VALUES (now() - make_interval(secs => ?), 'INFO', 'test', ?)",
        age.toSeconds(),
        text + " " + marker);
  }

  private List<String> textsWith(String part) {
    return jdbcTemplate.queryForList(
        "SELECT text FROM system_log WHERE position(? IN text) > 0", String.class, part);
  }

  private long linesFrom(String source) {
    return jdbcTemplate.queryForObject(
        "SELECT count(*) FROM system_log WHERE starts_with(source, ?)", Long.class, source);
  }

  private ResultActions search(Cookie caller, String text, String level, String query)
      throws Exception {
    return mockMvc.perform(
        post(LINES + "search" + query)
            .cookie(caller)
            .with(csrfToken())
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"text\": \"" + text + "\"" + level + "}"));
  }
}
