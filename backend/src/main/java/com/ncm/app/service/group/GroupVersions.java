package com.ncm.app.service.group;

import com.ncm.app.exception.ConflictException;
import java.util.Objects;

/** Keeps a change from overwriting one that another manager made first (spec A3.3 AC6). */
public final class GroupVersions {

  private GroupVersions() {}

  /**
   * Call it after the Group is locked, or another change could still come in between.
   *
   * @param stored null if there is nothing yet, like {@code seen}
   * @param seen the version that the visitor changed
   */
  public static <T> void requireUnchanged(T stored, T seen) {
    if (!Objects.equals(stored, seen)) {
      throw new ConflictException("Someone else changed this first. Load it again.");
    }
  }
}
