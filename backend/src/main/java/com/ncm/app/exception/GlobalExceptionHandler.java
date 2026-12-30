package com.ncm.app.exception;

import java.util.List;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.AuthenticationTrustResolver;
import org.springframework.security.authentication.AuthenticationTrustResolverImpl;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.authorization.FactorAuthorizationDecision;
import org.springframework.security.authorization.RequiredFactorError;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.FactorGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.switchuser.SwitchUserGrantedAuthority;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** The only place exceptions become HTTP responses (ARCHITECTURE §5.3). */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

  private static final String CODE_PROPERTY = "code";
  private static final String FIELD_ERRORS_PROPERTY = "fieldErrors";
  private static final String ERROR_ID_PROPERTY = "errorId";
  private static final String OPTIMISTIC_LOCK_DETAIL =
      "Someone else changed this first. Reload and try again.";

  private static final AuthenticationTrustResolver TRUST_RESOLVER =
      new AuthenticationTrustResolverImpl();

  private final boolean logExceptionMessages;
  private final ApplicationEventPublisher eventPublisher;

  /**
   * @param logExceptionMessages whether unexpected errors are logged with their messages. Only the
   *     {@code dev} profile turns this on, because messages can hold personal data.
   */
  public GlobalExceptionHandler(
      @Value("${ncm.errors.log-exception-messages:false}") boolean logExceptionMessages,
      ApplicationEventPublisher eventPublisher) {
    this.logExceptionMessages = logExceptionMessages;
    this.eventPublisher = eventPublisher;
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
    return problem(HttpStatus.CONFLICT, exception.getCode(), exception.getMessage());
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

  @ExceptionHandler
  ProblemDetail toProblem(AuthenticationException exception) {
    return notLoggedIn();
  }

  @ExceptionHandler
  ProblemDetail toProblem(LoginPausedException exception) {
    return problem(HttpStatus.UNAUTHORIZED, "LOGIN_PAUSED", exception.getMessage());
  }

  @ExceptionHandler
  ProblemDetail toProblem(WrongPasswordException exception) {
    return problem(HttpStatus.UNAUTHORIZED, "PASSWORD_WRONG", exception.getMessage());
  }

  @ExceptionHandler
  ProblemDetail toProblem(WrongCodeException exception) {
    return problem(HttpStatus.UNAUTHORIZED, "CODE_WRONG", exception.getMessage());
  }

  /** A broken login check, such as an unreachable database, is our error and not the visitor's. */
  @ExceptionHandler
  ProblemDetail toProblem(AuthenticationServiceException exception) {
    return toProblem((Exception) exception);
  }

  @ExceptionHandler
  ProblemDetail toProblem(CsrfException exception) {
    return problem(HttpStatus.FORBIDDEN, "CSRF_TOKEN_INVALID", "Reload the page and try again.");
  }

  /** Someone who isn't logged in gets 401, also when a service refused them. */
  @ExceptionHandler
  ProblemDetail toProblem(AccessDeniedException exception) {
    Authentication login = SecurityContextHolder.getContext().getAuthentication();
    if (!TRUST_RESOLVER.isAuthenticated(login)) {
      return notLoggedIn();
    }
    if (exception instanceof AuthorizationDeniedException denied
        && denied.getAuthorizationResult() instanceof FactorAuthorizationDecision decision) {
      return factorNeeded(decision.getFactorErrors().getFirst());
    }
    if (isImpersonation(login)) {
      return problem(
          HttpStatus.FORBIDDEN,
          "IMPERSONATION_REFUSED",
          "You can't do this while acting as a User.");
    }
    return problem(
        HttpStatus.FORBIDDEN, HttpStatus.FORBIDDEN.name(), "You are not allowed to do this.");
  }

  /** An Admin who acts as a User (spec A2.7 AC11). */
  private static boolean isImpersonation(Authentication login) {
    return login.getAuthorities().stream().anyMatch(SwitchUserGrantedAuthority.class::isInstance);
  }

  /**
   * Hides the details from the caller, because they can reveal how the system works. The error ID
   * lets the caller's report be matched to the log.
   */
  @ExceptionHandler
  ProblemDetail toProblem(Exception exception) {
    UUID errorId = UUID.randomUUID();
    logUnexpectedError(errorId, exception);
    eventPublisher.publishEvent(new UnexpectedErrorEvent(errorId, exception));
    ProblemDetail problem =
        problem(
            HttpStatus.INTERNAL_SERVER_ERROR,
            HttpStatus.INTERNAL_SERVER_ERROR.name(),
            "An unexpected error occurred.");
    problem.setProperty(ERROR_ID_PROPERTY, errorId);
    return problem;
  }

  /** Names each invalid field and its rule, never the submitted value (A2.1 AC8). */
  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException exception,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    List<FieldProblem> fieldProblems =
        exception.getFieldErrors().stream().map(GlobalExceptionHandler::fieldProblem).toList();
    exception.getBody().setProperty(FIELD_ERRORS_PROPERTY, fieldProblems);
    return super.handleMethodArgumentNotValid(exception, headers, status, request);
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

  /** Spring's own message for a value of the wrong type quotes the value, so it is replaced. */
  private static FieldProblem fieldProblem(FieldError error) {
    String message = error.isBindingFailure() ? "is not valid" : error.getDefaultMessage();
    return new FieldProblem(error.getField(), message);
  }

  /** Tells the frontend what to ask for, so it can then repeat the request (A2.1 AC13, AC17). */
  private static ProblemDetail factorNeeded(RequiredFactorError error) {
    String authority = error.getRequiredFactor().getAuthority();
    if (FactorGrantedAuthority.PASSWORD_AUTHORITY.equals(authority)) {
      return problem(
          HttpStatus.FORBIDDEN, "RECENT_PASSWORD_REQUIRED", "Enter your password again first.");
    }
    if (error.isExpired()) {
      return problem(HttpStatus.FORBIDDEN, "RECENT_CODE_REQUIRED", "Enter a new 2FA code first.");
    }
    return problem(HttpStatus.FORBIDDEN, "SECOND_FACTOR_REQUIRED", "Enter your 2FA code first.");
  }

  private static ProblemDetail notLoggedIn() {
    return problem(HttpStatus.UNAUTHORIZED, HttpStatus.UNAUTHORIZED.name(), "Log in first.");
  }

  private static ProblemDetail problem(HttpStatus status, String code, String detail) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setProperty(CODE_PROPERTY, code);
    return problem;
  }

  private record FieldProblem(String field, String message) {}
}
