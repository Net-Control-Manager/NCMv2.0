package com.ncm.app.service.systemstatus;

import com.ncm.app.dao.systemstatus.SystemLogRepository;
import com.ncm.app.model.systemstatus.SystemLogEntry;
import com.ncm.app.model.systemstatus.SystemLogLine;
import jakarta.annotation.PreDestroy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Stores the collected log lines (spec A2.7 AC20). */
@Service
@RequiredArgsConstructor
public class SystemLogWriter {

  private final SystemLogAppender systemLogAppender;
  private final SystemLogRepository systemLogRepository;

  /** Also stores the last lines when NCM stops. */
  @PreDestroy
  public void storeWaitingLines() {
    systemLogAppender.runWithoutCollecting(
        () -> systemLogAppender.getWaitingLines().storeAll(this::store));
  }

  /** Lost lines are counted with a line of their own. */
  private void store(List<SystemLogLine> batch, int lostCount) {
    List<SystemLogLine> lines = new ArrayList<>(batch);
    if (lostCount > 0) {
      String text = "%d log lines were lost. The server's own log has them.".formatted(lostCount);
      lines.add(new SystemLogLine(Instant.now(), "WARN", SystemLogWriter.class.getName(), text));
    }
    systemLogRepository.saveAll(lines.stream().map(SystemLogEntry::new).toList());
  }
}
