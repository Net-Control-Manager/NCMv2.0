package com.ncm.app.model;

import java.time.Instant;
import java.util.UUID;

/**
 * One recorded Admin action. Only IDs and the kind, never personal data or secrets.
 *
 * @param adminId the Admin who did it, or null for {@link AdminActionKind#FIRST_ADMIN_CREATED}
 * @param subjectId the Admin, User or station token that was changed, or the Admin who did it
 */
public record AdminAction(AdminActionKind kind, UUID adminId, UUID subjectId, Instant happenedAt) {}
