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
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@ExtendWith(OutputCaptureExtension.class)
class GlobalExceptionHandlerTest {

  private static final String MESSAGE = "secret internal detail";
  private static final String CAUSE_MESSAGE = "secret cause detail";

  private final MockMvc mockMvc = mockMvcLoggingMessages(false);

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

  private static MockMvc mockMvcLoggingMessages(boolean logExceptionMessages) {
    return MockMvcBuilders.standaloneSetup(new FailingController())
        .setControllerAdvice(new GlobalExceptionHandler(logExceptionMessages))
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
  }
}
