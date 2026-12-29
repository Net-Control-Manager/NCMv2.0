package com.ncm.app.model;

import java.time.Instant;
import java.util.UUID;

/**
 * One recorded Admin action. Only IDs and the kind, never personal data or secrets.
 *
 * @param adminId the Admin who did it, or null for {@link AdminActionKind#FIRST_ADMIN_CREATED}
 * @param subjectId the ID of the Admin, User or station token that was changed, or of the Admin who
 *     did it. The kind says which. A text, because not everything has a UUID
 */
public record AdminAction(
    AdminActionKind kind, UUID adminId, String subjectId, Instant happenedAt) {}
