package com.ncm.app.model.systemstatus;

import java.time.Instant;

/**
 * A log line that isn't stored yet.
 *
 * @param source the name of the logger, which is the class that wrote the line
 */
public record SystemLogLine(Instant loggedAt, String level, String source, String text) {}
