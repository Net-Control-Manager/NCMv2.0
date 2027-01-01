package com.ncm.app.exception;

import static org.assertj.core.api.Assertions.assertThat;

import com.ncm.IntegrationTest;
import com.ncm.TestSystemErrors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.ProblemDetail;

@ExtendWith(OutputCaptureExtension.class)
class UnexpectedErrorLoggingIntegrationTest extends IntegrationTest {

  @Autowired private GlobalExceptionHandler handler;
  @Autowired private TestSystemErrors testSystemErrors;

  /** The visitor gets the same ID, so an Admin finds the error that someone reports. */
  @Test
  void A27_AC21_AC22_theAdminsSeeTheErrorWithItsIdAndWithoutItsMessage() {
    testSystemErrors.deleteAll();

    ProblemDetail answer = handler.toProblem(new IllegalStateException("secret detail"));

    assertThat(testSystemErrors.all())
        .singleElement()
        .asString()
        .contains("Error ID: " + answer.getProperties().get("errorId"))
        .doesNotContain("secret detail");
  }

  @Test
  void R2_testProfileLeavesMessageLoggingOff(CapturedOutput log) {
    handler.toProblem(new IllegalStateException("secret integration detail"));

    assertThat(log.getOut())
        .contains(IllegalStateException.class.getName())
        .doesNotContain("secret integration detail");
  }
}
