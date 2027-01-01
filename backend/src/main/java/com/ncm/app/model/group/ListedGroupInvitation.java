package com.ncm.app.model.group;

import java.time.Instant;
import java.util.UUID;

/** An open invitation with what its receiver needs to know about the Group. */
public record ListedGroupInvitation(
    UUID id, String groupName, String groupCallsign, Instant expiresAt) {}
