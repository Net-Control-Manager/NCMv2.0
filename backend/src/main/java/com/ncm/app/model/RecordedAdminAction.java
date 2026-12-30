package com.ncm.app.model;

import java.time.Instant;
import java.util.UUID;

/**
 * An Admin action as it was recorded, in one of the two databases.
 *
 * @param id different in each, also between the databases
 * @param adminId null for {@link AdminActionKind#FIRST_ADMIN_CREATED}, and for service keys that
 *     were changed before there were Admins
 * @param subjectId what was changed, or the name of the service key
 * @param detail what the kind and the subject don't say, or null
 */
public record RecordedAdminAction(
    String id,
    AdminActionKind kind,
    UUID adminId,
    String subjectId,
    String detail,
    Instant happenedAt) {}
