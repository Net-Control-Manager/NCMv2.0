package com.ncm.app.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.ncm.app.exception.UnexpectedErrorEvent;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

@ExtendWith(OutputCaptureExtension.class)
class ScheduledJobErrorsTest {

  @Test
  void AC22_aFailedJobIsReportedWithoutItsMessageAndRunsAgain(CapturedOutput log) {
    List<Object> events = new CopyOnWriteArrayList<>();
    ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
    try {
      new ScheduledJobErrors(events::add).customize(scheduler);
      scheduler.initialize();

      scheduler.scheduleWithFixedDelay(
          () -> {
            throw new IllegalStateException("ada@example.com");
          },
          Duration.ofMillis(10));

      await().until(() -> events.size() >= 2);
    } finally {
      scheduler.shutdown();
    }

    UnexpectedErrorEvent event = (UnexpectedErrorEvent) events.getFirst();
    assertThat(event.exception()).isInstanceOf(IllegalStateException.class);
    assertThat(log).contains("Failed job, error " + event.errorId()).doesNotContain("ada@");
  }
}
