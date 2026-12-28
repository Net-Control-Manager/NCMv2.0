package com.ncm.app.exception;

import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** The only place exceptions become HTTP responses (ARCHITECTURE §5.3). */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

  private static final String CODE_PROPERTY = "code";
  private static final String ERROR_ID_PROPERTY = "errorId";
  private static final String OPTIMISTIC_LOCK_DETAIL =
      "Someone else changed this first. Reload and try again.";

  private final boolean logExceptionMessages;

  /**
   * @param logExceptionMessages whether unexpected errors are logged with their messages. Only the
   *     {@code dev} profile turns this on, because messages can hold personal data.
   */
  public GlobalExceptionHandler(
      @Value("${ncm.errors.log-exception-messages:false}") boolean logExceptionMessages) {
    this.logExceptionMessages = logExceptionMessages;
  }

  @ExceptionHandler
  ProblemDetail toProblem(NotFoundException exception) {
    return problem(HttpStatus.NOT_FOUND, HttpStatus.NOT_FOUND.name(), exception.getMessage());
  }

  @ExceptionHandler
  ProblemDetail toProblem(PermissionDeniedException exception) {
    return problem(HttpStatus.FORBIDDEN, HttpStatus.FORBIDDEN.name(), exception.getMessage());
  }

  @ExceptionHandler
  ProblemDetail toProblem(ConflictException exception) {
    return problem(HttpStatus.CONFLICT, HttpStatus.CONFLICT.name(), exception.getMessage());
  }

  /** A version conflict on an entity (ARCHITECTURE §4.8). The message names entities and IDs. */
  @ExceptionHandler
  ProblemDetail toProblem(OptimisticLockingFailureException exception) {
    return problem(HttpStatus.CONFLICT, HttpStatus.CONFLICT.name(), OPTIMISTIC_LOCK_DETAIL);
  }

  @ExceptionHandler
  ProblemDetail toProblem(BusinessRuleException exception) {
    return problem(HttpStatus.UNPROCESSABLE_CONTENT, exception.getCode(), exception.getMessage());
  }

  @ExceptionHandler
  ProblemDetail toProblem(ExternalServiceException exception) {
    return problem(HttpStatus.BAD_GATEWAY, exception.getCode(), exception.getMessage());
  }

  /**
   * Hides the details from the caller, because they can reveal how the system works. The error ID
   * lets the caller's report be matched to the log.
   */
  @ExceptionHandler
  ProblemDetail toProblem(Exception exception) {
    UUID errorId = UUID.randomUUID();
    logUnexpectedError(errorId, exception);
    ProblemDetail problem =
        problem(
            HttpStatus.INTERNAL_SERVER_ERROR,
            HttpStatus.INTERNAL_SERVER_ERROR.name(),
            "An unexpected error occurred.");
    problem.setProperty(ERROR_ID_PROPERTY, errorId);
    return problem;
  }

  /** Adds the code to errors Spring raises itself, such as an unknown path. */
  @Override
  protected ResponseEntity<Object> createResponseEntity(
      Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    if (body instanceof ProblemDetail problem) {
      problem.setProperty(CODE_PROPERTY, HttpStatus.valueOf(status.value()).name());
    }
    return super.createResponseEntity(body, headers, status, request);
  }

  private void logUnexpectedError(UUID errorId, Exception exception) {
    if (logExceptionMessages) {
      log.error("Unexpected error {}", errorId, exception);
      return;
    }
    log.error("Unexpected error {}: {}", errorId, ExceptionSummary.withoutMessages(exception));
  }

  private static ProblemDetail problem(HttpStatus status, String code, String detail) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setProperty(CODE_PROPERTY, code);
    return problem;
  }
}
