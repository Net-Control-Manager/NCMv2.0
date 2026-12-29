package com.ncm.app.exception;

import java.util.UUID;

/**
 * Something failed that nobody expected. Published because this package may not call a service.
 *
 * @param errorId is also in the log, and in the answer to the visitor if there was one
 */
public record UnexpectedErrorEvent(UUID errorId, Throwable exception) {}
