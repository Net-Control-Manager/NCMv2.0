package com.ncm.common;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerTest {

  private final MockMvc mockMvc =
      MockMvcBuilders.standaloneSetup(new FailingController())
          .setControllerAdvice(new GlobalExceptionHandler())
          .build();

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
  void unexpectedErrorHidesItsDetails() throws Exception {
    expectProblem("/unexpected", 500, "INTERNAL_SERVER_ERROR", "An unexpected error occurred.");
  }

  @Test
  void springsOwnErrorsGetACode() throws Exception {
    mockMvc
        .perform(post("/not-found"))
        .andExpect(status().isMethodNotAllowed())
        .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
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

    @GetMapping("/unexpected")
    void unexpected() {
      throw new IllegalStateException("secret internal detail");
    }
  }
}
