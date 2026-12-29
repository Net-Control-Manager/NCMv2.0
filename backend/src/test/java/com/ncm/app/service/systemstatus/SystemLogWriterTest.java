package com.ncm.app.service.systemstatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

import com.ncm.app.dao.systemstatus.SystemLogRepository;
import com.ncm.app.model.systemstatus.SystemLogEntry;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.stream.IntStream;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.mockito.stubbing.Answer;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.CannotCreateTransactionException;

/** With a made-up database that can be missing, slow or strict. */
@Slf4j
@Timeout(30)
class SystemLogWriterTest {

  private final SystemLogRepository repository = mock(SystemLogRepository.class);
  private final SystemLogAppender appender = new SystemLogAppender();
  private final SystemLogWriter writer = new SystemLogWriter(appender, repository);
  private final List<String> storedTexts = new ArrayList<>();

  @BeforeEach
  void collectLines() {
    databaseWorks();
    appender.attach();
  }

  @AfterEach
  void stopCollecting() {
    appender.detach();
  }

  @Test
  void AC20_linesOfAMissingDatabaseAreStoredWhenItIsBack() {
    doThrow(new CannotCreateTransactionException("away")).when(repository).saveAll(anyIterable());
    log.info("first");
    writer.storeWaitingLines();
    log.info("second");
    databaseWorks();

    writer.storeWaitingLines();
    writer.storeWaitingLines();

    assertThat(storedTexts).containsExactly("first", "second");
  }

  @Test
  void AC20_aSlowDatabaseDoesNotHoldUpWhoeverLogs() throws Exception {
    CountDownLatch isStoring = new CountDownLatch(1);
    CountDownLatch mayContinue = new CountDownLatch(1);
    doAnswer(
            call -> {
              isStoring.countDown();
              mayContinue.await();
              return List.of();
            })
        .when(repository)
        .saveAll(anyIterable());
    log.info("first");
    Thread slow = Thread.ofPlatform().start(writer::storeWaitingLines);
    isStoring.await();

    logLines(WaitingRecords.CAPACITY + 10);

    assertThat(slow.isAlive()).isTrue();
    mayContinue.countDown();
    slow.join();
  }

  @Test
  void AC20_linesWithoutRoomAreCountedInALineOfTheirOwn() {
    logLines(WaitingRecords.CAPACITY + 3);

    writer.storeWaitingLines();
    log.info("later");
    writer.storeWaitingLines();

    assertThat(storedTexts)
        .hasSize(WaitingRecords.CAPACITY + 2)
        .contains("3 log lines were lost. The server's own log has them.")
        .endsWith("later");
  }

  /** Otherwise one bad line would hold up all later ones. */
  @Test
  void AC20_linesThatTheDatabaseRefusesAreCountedAndNotTriedAgain() {
    doThrow(new DataIntegrityViolationException("refused")).when(repository).saveAll(anyIterable());
    log.info("refused");
    writer.storeWaitingLines();
    databaseWorks();

    writer.storeWaitingLines();

    assertThat(storedTexts)
        .containsExactly("1 log lines were lost. The server's own log has them.");
  }

  @Test
  void AC20_storingLinesCreatesNoNewOnes() {
    doAnswer(
            call -> {
              log.warn("written while storing");
              throw new CannotCreateTransactionException("away");
            })
        .when(repository)
        .saveAll(anyIterable());
    log.info("first");
    writer.storeWaitingLines();
    databaseWorks();

    writer.storeWaitingLines();

    assertThat(storedTexts).containsExactly("first");
  }

  private static void logLines(int count) {
    IntStream.range(0, count).forEach(number -> log.info("Line {}", number));
  }

  private void databaseWorks() {
    Answer<List<SystemLogEntry>> store =
        call -> {
          Iterable<SystemLogEntry> entries = call.getArgument(0);
          entries.forEach(entry -> storedTexts.add(entry.getText()));
          return List.of();
        };
    doAnswer(store).when(repository).saveAll(anyIterable());
  }
}
