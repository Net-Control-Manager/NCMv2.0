package com.ncm.app.model.group;

import java.time.Instant;
import java.util.UUID;

/** A Group in the list for Admins, with what other tables know about it. */
public record ListedGroup(
    UUID id,
    String name,
    String callsign,
    String groupType,
    Instant dateAdded,
    int activeManagerCount,
    boolean isDeleted) {}
