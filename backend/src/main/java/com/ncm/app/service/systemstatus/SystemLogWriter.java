package com.ncm.app.service.systemstatus;

import com.ncm.app.dao.systemstatus.SystemLogRepository;
import com.ncm.app.exception.ExceptionSummary;
import com.ncm.app.model.systemstatus.SystemLogEntry;
import com.ncm.app.model.systemstatus.SystemLogLine;
import jakarta.annotation.PreDestroy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionException;

/** Stores the collected log lines (spec A2.7 AC20). */
@Slf4j
@Service
@RequiredArgsConstructor
public class SystemLogWriter {

  private final SystemLogAppender systemLogAppender;
  private final SystemLogRepository systemLogRepository;

  /**
   * Also stores the last lines when NCM stops. If the database is away, the lines wait for the next
   * call.
   */
  @PreDestroy
  public synchronized void storeWaitingLines() {
    systemLogAppender.runWithoutCollecting(this::storeAll);
  }

  private void storeAll() {
    boolean isStored = true;
    while (isStored && isAnythingWaiting()) {
      isStored = storeNextBatch();
    }
  }

  private boolean isAnythingWaiting() {
    return !waitingLines().nextBatch().isEmpty() || waitingLines().lostCount() > 0;
  }

  private boolean storeNextBatch() {
    List<SystemLogLine> lines = waitingLines().nextBatch();
    int lostCount = waitingLines().lostCount();
    try {
      systemLogRepository.saveAll(toEntries(lines, lostCount));
      waitingLines().removeStored(lines.size());
      waitingLines().removeFromLostCount(lostCount);
      return true;
    } catch (DataIntegrityViolationException exception) {
      waitingLines().removeRefused(lines.size());
      logFailure(exception);
    } catch (DataAccessException | TransactionException exception) {
      logFailure(exception);
    }
    return false;
  }

  /** Lost lines are counted with a line of their own. */
  private static List<SystemLogEntry> toEntries(List<SystemLogLine> lines, int lostCount) {
    List<SystemLogLine> all = new ArrayList<>(lines);
    if (lostCount > 0) {
      String text = "%d log lines were lost. The server's own log has them.".formatted(lostCount);
      all.add(new SystemLogLine(Instant.now(), "WARN", SystemLogWriter.class.getName(), text));
    }
    return all.stream().map(SystemLogEntry::new).toList();
  }

  /** Only for the server's own log. */
  private static void logFailure(RuntimeException exception) {
    log.warn("Log lines weren't stored: {}", ExceptionSummary.withoutMessages(exception));
  }

  private WaitingRecords<SystemLogLine> waitingLines() {
    return systemLogAppender.getWaitingLines();
  }
}
