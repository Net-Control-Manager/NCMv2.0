package com.ncm.app.exception;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Describes an exception and its causes by class name and stack frames only. Messages are left out
 * because they can hold personal data, such as the row values in a database error.
 */
public final class ExceptionSummary {

  private ExceptionSummary() {}

  public static String withoutMessages(Throwable exception) {
    StringBuilder summary = new StringBuilder();
    Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<>());
    for (Throwable current = exception; current != null && seen.add(current); ) {
      appendClassAndFrames(summary, current);
      current = current.getCause();
    }
    return summary.toString();
  }

  private static void appendClassAndFrames(StringBuilder summary, Throwable exception) {
    if (!summary.isEmpty()) {
      summary.append("\nCaused by: ");
    }
    summary.append(exception.getClass().getName());
    for (StackTraceElement frame : exception.getStackTrace()) {
      summary.append("\n\tat ").append(frame);
    }
  }
}
