package com.ncm.app.dto.email;

import java.util.List;
import java.util.UUID;

/** How a bulk send went. The batch ID finds all of its emails in the email log. */
public record BulkEmailResult(UUID batchId, int sentCount, List<UUID> failedEmailLogIds) {}
