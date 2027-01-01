package com.ncm.app.service.group;

import com.ncm.app.model.ImpersonatedChange;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** What the NCO reads at the start or at the end of a net. Both work in the same way. */
@Getter(AccessLevel.PACKAGE)
@RequiredArgsConstructor
public enum GroupTextKind {
  PREAMBLE(
      "Preamble",
      ImpersonatedChange.PREAMBLE_CREATED,
      ImpersonatedChange.PREAMBLE_CHANGED,
      ImpersonatedChange.PREAMBLE_DELETED),
  CLOSING(
      "Closing",
      ImpersonatedChange.CLOSING_CREATED,
      ImpersonatedChange.CLOSING_CHANGED,
      ImpersonatedChange.CLOSING_DELETED);

  private final String label;
  private final ImpersonatedChange created;
  private final ImpersonatedChange changed;
  private final ImpersonatedChange deleted;
}
