package com.ncm.app.exception;

import static org.assertj.core.api.Assertions.assertThat;

import com.ncm.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class UnexpectedErrorLoggingIntegrationTest extends IntegrationTest {

  @Autowired private GlobalExceptionHandler handler;

  @Test
  void R2_testProfileLeavesMessageLoggingOff(CapturedOutput log) {
    handler.toProblem(new IllegalStateException("secret integration detail"));

    assertThat(log.getOut())
        .contains(IllegalStateException.class.getName())
        .doesNotContain("secret integration detail");
  }
}
