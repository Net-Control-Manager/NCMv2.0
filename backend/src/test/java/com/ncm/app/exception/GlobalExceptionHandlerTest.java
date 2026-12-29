package com.ncm.app.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.authorization.AllRequiredFactorsAuthorizationManager;
import org.springframework.security.authorization.RequiredFactor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.FactorGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@ExtendWith(OutputCaptureExtension.class)
class GlobalExceptionHandlerTest {

  private static final String MESSAGE = "secret internal detail";
  private static final String CAUSE_MESSAGE = "secret cause detail";

  private final MockMvc mockMvc = mockMvcLoggingMessages(false);

  @AfterEach
  void logOut() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void notFoundBecomes404() throws Exception {
    expectProblem("/not-found", 404, "NOT_FOUND", "No such net.");
  }

  @Test
  void permissionDeniedBecomes403() throws Exception {
    expectProblem("/denied", 403, "FORBIDDEN", "Not your net.");
  }

  @Test
  void conflictBecomes409() throws Exception {
    expectProblem("/conflict", 409, "CONFLICT", "Net was changed.");
  }

  @Test
  void R1_optimisticLockFailureBecomes409() throws Exception {
    expectProblem(
        "/version-conflict",
        409,
        "CONFLICT",
        "Someone else changed this first. Reload and try again.");
  }

  @Test
  void R1_optimisticLockResponseHidesExceptionMessage() throws Exception {
    mockMvc
        .perform(get("/version-conflict"))
        .andExpect(content().string(not(containsString("Net#42"))));
  }

  @Test
  void businessRuleBecomes422WithItsOwnCode() throws Exception {
    expectProblem("/rule", 422, "NET_ALREADY_CLOSED", "The net is closed.");
  }

  @Test
  void AC14_externalServiceFailureBecomes502WithItsOwnCode() throws Exception {
    expectProblem("/external-service", 502, "EMAIL_NOT_SENT", "The email couldn't be sent.");
  }

  @Test
  void unexpectedErrorHidesItsDetails() throws Exception {
    expectProblem("/unexpected", 500, "INTERNAL_SERVER_ERROR", "An unexpected error occurred.");
  }

  @Test
  void R2_unexpectedErrorReturnsErrorIdThatIsLogged(CapturedOutput log) throws Exception {
    String body =
        mockMvc.perform(get("/unexpected")).andReturn().getResponse().getContentAsString();
    String errorId = JsonPath.read(body, "$.errorId");

    assertThat(UUID.fromString(errorId)).isNotNull();
    assertThat(log.getOut()).contains("Unexpected error " + errorId);
  }

  @Test
  void R2_logOmitsExceptionMessagesByDefault(CapturedOutput log) throws Exception {
    mockMvc.perform(get("/unexpected"));

    assertThat(log.getOut())
        .contains(IllegalStateException.class.getName())
        .contains("Caused by: " + IllegalArgumentException.class.getName())
        .doesNotContain(MESSAGE)
        .doesNotContain(CAUSE_MESSAGE);
  }

  @Test
  void R2_devLogsFullException(CapturedOutput log) throws Exception {
    mockMvcLoggingMessages(true).perform(get("/unexpected"));

    assertThat(log.getOut()).contains(MESSAGE).contains(CAUSE_MESSAGE);
  }

  @Test
  void springsOwnErrorsGetACode() throws Exception {
    mockMvc
        .perform(post("/not-found"))
        .andExpect(status().isMethodNotAllowed())
        .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
  }

  @Test
  void AC6_aSecurityErrorOfSomeoneNotLoggedInBecomes401() throws Exception {
    expectProblem("/bad-login", 401, "UNAUTHORIZED", "Log in first.");
    expectProblem("/access-denied", 401, "UNAUTHORIZED", "Log in first.");
  }

  @Test
  void AC14_aPausedLoginBecomes401WithItsOwnCode() throws Exception {
    expectProblem(
        "/paused", 401, "LOGIN_PAUSED", "Too many wrong attempts. Try again in 15 minutes.");
  }

  @Test
  void AC6_accessDeniedBecomes403ForSomeoneLoggedIn() throws Exception {
    SecurityContextHolder.getContext()
        .setAuthentication(new TestingAuthenticationToken("user:1", null, "ROLE_USER"));

    expectProblem("/access-denied", 403, "FORBIDDEN", "You are not allowed to do this.");
  }

  @Test
  void A22_AC4_aWrongPasswordBecomes401() throws Exception {
    expectProblem(
        "/wrong-password", 401, "PASSWORD_WRONG", "The email address or password isn't right.");
  }

  @Test
  void AC13_aWrongCodeBecomes401() throws Exception {
    expectProblem(
        "/wrong-code", 401, "CODE_WRONG", "This code isn't right, or it was already used.");
  }

  @Test
  void AC17_anActionThatNeedsAConfirmationSaysWhichOne() throws Exception {
    SecurityContextHolder.getContext()
        .setAuthentication(
            new TestingAuthenticationToken("user:1", null, List.of(factor("FACTOR_CODE"))));

    expectProblem("/needs/FACTOR_CODE", 403, "RECENT_CODE_REQUIRED", "Enter a new 2FA code first.");
    expectProblem(
        "/needs/FACTOR_OTHER", 403, "SECOND_FACTOR_REQUIRED", "Enter your 2FA code first.");
    expectProblem(
        "/needs/FACTOR_PASSWORD",
        403,
        "RECENT_PASSWORD_REQUIRED",
        "Enter your password again first.");
  }

  private static GrantedAuthority factor(String authority) {
    return FactorGrantedAuthority.withAuthority(authority).issuedAt(Instant.EPOCH).build();
  }

  @Test
  void AC6_aBrokenLoginCheckIsAnUnexpectedError() throws Exception {
    expectProblem("/broken-login", 500, "INTERNAL_SERVER_ERROR", "An unexpected error occurred.");
  }

  @Test
  void AC8_invalidBodyBecomes400NamingTheFieldsWithoutTheirValues() throws Exception {
    mockMvc
        .perform(
            post("/body")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"callsign\": \"submitted-value\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
        .andExpect(jsonPath("$.fieldErrors[0].field").value("callsign"))
        .andExpect(jsonPath("$.fieldErrors[0].message").value("size must be between 0 and 6"))
        .andExpect(content().string(not(containsString("submitted-value"))));
  }

  @Test
  void AC8_aBodyThatCannotBeReadDoesNotRepeatItsContent() throws Exception {
    mockMvc
        .perform(post("/body").contentType(MediaType.APPLICATION_JSON).content("submitted-value"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
        .andExpect(content().string(not(containsString("submitted-value"))));
  }

  private static MockMvc mockMvcLoggingMessages(boolean logExceptionMessages) {
    return MockMvcBuilders.standaloneSetup(new FailingController())
        .setControllerAdvice(new GlobalExceptionHandler(logExceptionMessages, event -> {}))
        .build();
  }

  private void expectProblem(String path, int status, String code, String detail) throws Exception {
    ResultActions response = mockMvc.perform(get(path));
    response
        .andExpect(status().is(status))
        .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(status))
        .andExpect(jsonPath("$.code").value(code))
        .andExpect(jsonPath("$.detail").value(detail));
  }

  @RestController
  static class FailingController {

    @GetMapping("/not-found")
    void notFound() {
      throw new NotFoundException("No such net.");
    }

    @GetMapping("/denied")
    void denied() {
      throw new PermissionDeniedException("Not your net.");
    }

    @GetMapping("/conflict")
    void conflict() {
      throw new ConflictException("Net was changed.");
    }

    @GetMapping("/version-conflict")
    void versionConflict() {
      throw new ObjectOptimisticLockingFailureException(
          "Net#42 was updated by another transaction", null);
    }

    @GetMapping("/rule")
    void rule() {
      throw new BusinessRuleException("NET_ALREADY_CLOSED", "The net is closed.");
    }

    @GetMapping("/external-service")
    void externalService() {
      throw new ExternalServiceException("EMAIL_NOT_SENT", "The email couldn't be sent.");
    }

    @GetMapping("/unexpected")
    void unexpected() {
      throw new IllegalStateException(MESSAGE, new IllegalArgumentException(CAUSE_MESSAGE));
    }

    @GetMapping("/bad-login")
    void badLogin() {
      throw new BadCredentialsException(MESSAGE);
    }

    @GetMapping("/paused")
    void paused() {
      throw new LoginPausedException();
    }

    @GetMapping("/wrong-password")
    void wrongPassword() {
      throw new WrongPasswordException();
    }

    @GetMapping("/wrong-code")
    void wrongCode() {
      throw new WrongCodeException();
    }

    /** Asks for this factor from the last 10 minutes. */
    @GetMapping("/needs/{authority}")
    void needs(@PathVariable String authority) {
      RequiredFactor factor =
          RequiredFactor.withAuthority(authority).validDuration(Duration.ofMinutes(10)).build();
      AllRequiredFactorsAuthorizationManager.builder()
          .requireFactor(factor)
          .build()
          .verify(() -> SecurityContextHolder.getContext().getAuthentication(), this);
    }

    @GetMapping("/broken-login")
    void brokenLogin() {
      throw new InternalAuthenticationServiceException(MESSAGE);
    }

    @GetMapping("/access-denied")
    void accessDenied() {
      throw new AccessDeniedException(MESSAGE);
    }

    @PostMapping("/body")
    void body(@Valid @RequestBody CallsignBody body) {}
  }

  record CallsignBody(@Size(max = 6) String callsign) {}
}
