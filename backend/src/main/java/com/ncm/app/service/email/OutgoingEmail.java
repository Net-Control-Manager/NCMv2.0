package com.ncm.app.service.email;

import com.ncm.app.dto.email.EmailBody;
import com.ncm.app.dto.email.EmailDetails;
import java.util.UUID;

/** A complete, checked email. A basic email has no template key; a single one has no batch ID. */
record OutgoingEmail(
    String sender, EmailDetails details, EmailBody body, String templateKey, UUID bulkBatchId) {}
