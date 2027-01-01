package com.ncm.app.model;

import java.util.Set;
import java.util.UUID;

/**
 * Finds what one of these Admins did, and every action of one of these kinds.
 *
 * @param kinds names of {@link AdminActionKind}
 */
public record AdminActionFilter(Set<UUID> adminIds, Set<String> kinds) {

  public UUID[] adminIdArray() {
    return adminIds.toArray(UUID[]::new);
  }

  public String[] kindArray() {
    return kinds.toArray(String[]::new);
  }
}
