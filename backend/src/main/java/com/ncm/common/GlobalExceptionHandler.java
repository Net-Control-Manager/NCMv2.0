package com.ncm.common;

import lombok.extern.slf4j.Slf4j;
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

  @ExceptionHandler
  ProblemDetail toProblem(BusinessRuleException exception) {
    return problem(HttpStatus.UNPROCESSABLE_CONTENT, exception.getCode(), exception.getMessage());
  }

  /** Hides the details from the caller, because they can reveal how the system works. */
  @ExceptionHandler
  ProblemDetail toProblem(Exception exception) {
    log.error("Unexpected error", exception);
    return problem(
        HttpStatus.INTERNAL_SERVER_ERROR,
        HttpStatus.INTERNAL_SERVER_ERROR.name(),
        "An unexpected error occurred.");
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

  private static ProblemDetail problem(HttpStatus status, String code, String detail) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setProperty(CODE_PROPERTY, code);
    return problem;
  }
}
