package com.ncm.app.service.systemstatus;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxy;
import ch.qos.logback.core.UnsynchronizedAppenderBase;
import com.ncm.app.exception.ExceptionSummary;
import com.ncm.app.model.systemstatus.SystemLogLine;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.Getter;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Collects log lines for the system log (spec A2.7 AC20), in addition to the server's own log.
 *
 * <p>The text is stored only if NCM's own code wrote the line, because that code never logs
 * personal data (ARCHITECTURE §8). Nobody can promise that for libraries: a database driver, for
 * example, quotes the row that it couldn't save. Of their lines only warnings and errors are
 * stored, without the text. Messages of exceptions are never stored (AC21).
 */
@Component
class SystemLogAppender extends UnsynchronizedAppenderBase<ILoggingEvent> {

  static final String TEXT_OF_A_LIBRARY =
      "Written by a library. The text is only in the server's own log, because it can hold personal"
          + " data.";

  private static final String OWN_PACKAGE = "com.ncm.";
  private static final int MAX_TEXT_LENGTH = 20_000;

  @Getter private final WaitingRecords<SystemLogLine> waitingLines = new WaitingRecords<>();
  private final ThreadLocal<Boolean> isIgnored = ThreadLocal.withInitial(() -> false);

  @PostConstruct
  void attach() {
    setContext((LoggerContext) LoggerFactory.getILoggerFactory());
    start();
    rootLogger().addAppender(this);
  }

  @PreDestroy
  void detach() {
    rootLogger().detachAppender(this);
    stop();
  }

  /** Storing log lines must not create new ones, or that would never end. */
  void runWithoutCollecting(Runnable action) {
    isIgnored.set(true);
    try {
      action.run();
    } finally {
      isIgnored.remove();
    }
  }

  @Override
  protected void append(ILoggingEvent event) {
    if (isIgnored.get() || !event.getLevel().isGreaterOrEqual(Level.INFO)) {
      return;
    }
    if (isWrittenByNcm(event)) {
      collect(event, event.getFormattedMessage());
    } else if (event.getLevel().isGreaterOrEqual(Level.WARN)) {
      collect(event, TEXT_OF_A_LIBRARY);
    }
  }

  /** The name of the logger isn't enough: Spring's base classes log with the name of our class. */
  private static boolean isWrittenByNcm(ILoggingEvent event) {
    if (!event.getLoggerName().startsWith(OWN_PACKAGE)) {
      return false;
    }
    StackTraceElement[] callers = event.getCallerData();
    return callers.length > 0 && callers[0].getClassName().startsWith(OWN_PACKAGE);
  }

  private void collect(ILoggingEvent event, String message) {
    String text = message + exceptionSummary(event);
    waitingLines.add(
        new SystemLogLine(
            event.getInstant(),
            event.getLevel().toString(),
            event.getLoggerName(),
            text.substring(0, Math.min(text.length(), MAX_TEXT_LENGTH))));
  }

  private static String exceptionSummary(ILoggingEvent event) {
    return event.getThrowableProxy() instanceof ThrowableProxy proxy
        ? "\n" + ExceptionSummary.withoutMessages(proxy.getThrowable())
        : "";
  }

  private static Logger rootLogger() {
    return (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
  }
}
