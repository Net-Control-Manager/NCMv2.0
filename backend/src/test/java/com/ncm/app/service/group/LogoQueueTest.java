package com.ncm.app.service.group;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.equalTo;

import com.ncm.app.exception.BusinessRuleException;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** Spec A3.2 AC7: uploads can't use up the threads or the memory of NCM. */
class LogoQueueTest {

  private static final byte[] LOGO = {1};

  private final LogoQueue logoQueue = new LogoQueue();
  private final AtomicInteger refused = new AtomicInteger();
  private final AtomicInteger made = new AtomicInteger();

  @Test
  void AC7_onlyAFewUploadsWaitAndNotForLong() throws InterruptedException {
    CountDownLatch started = new CountDownLatch(1);
    CompletableFuture<Void> finished = new CompletableFuture<>();
    try (ExecutorService uploads = Executors.newVirtualThreadPerTaskExecutor()) {
      uploads.submit(() ->
          logoQueue.makeInTurn(() -> {
            started.countDown();
            finished.join();
            return LOGO;
          }));
      started.await();

      try {
        for (int i = 0; i < 20; i++) {
          uploads.submit(this::upload);
        }

        int refusedAtOnce = 20 - (LogoQueue.MAX_UPLOADS - 1);
        await().atMost(Duration.ofSeconds(2)).untilAtomic(refused, equalTo(refusedAtOnce));
        await().atMost(Duration.ofSeconds(5)).untilAtomic(refused, equalTo(20));
        assertThat(made).hasValue(0);
      } finally {
        finished.complete(null);
      }
    }
  }

  @Test
  void AC7_afterAnUploadTheNextOneHasItsTurnAlsoIfTheFileWasRefused() {
    for (int i = 0; i <= LogoQueue.MAX_UPLOADS; i++) {
      assertThatThrownBy(() ->
              logoQueue.makeInTurn(() -> {
                throw new IllegalArgumentException("unreadable");
              }))
          .isInstanceOf(IllegalArgumentException.class);
    }

    assertThat(logoQueue.makeInTurn(() -> LOGO)).isEqualTo(LOGO);
  }

  private void upload() {
    try {
      logoQueue.makeInTurn(() -> {
        made.incrementAndGet();
        return LOGO;
      });
    } catch (BusinessRuleException exception) {
      assertThat(exception.getCode()).isEqualTo("LOGO_BUSY");
      refused.incrementAndGet();
    }
  }
}
