package com.ncm.app.model;

import java.time.Instant;
import java.util.UUID;

/**
 * One recorded Admin action. Only IDs and fixed texts, never personal data or secrets.
 *
 * @param adminId the Admin who did it, or null for {@link AdminActionKind#FIRST_ADMIN_CREATED}
 * @param subjectId the ID of the Admin, User or station token that was changed, or of the Admin who
 *     did it. The kind says which. A text, because not everything has a UUID
 * @param detail what the kind and the subject don't say, or null. Also only IDs and fixed texts
 */
public record AdminAction(
    AdminActionKind kind, UUID adminId, String subjectId, String detail, Instant happenedAt) {}
