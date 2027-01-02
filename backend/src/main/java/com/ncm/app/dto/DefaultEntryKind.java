package com.ncm.app.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** The lists of default entries that Admins manage (spec A3.7 AC5). */
@Getter
@RequiredArgsConstructor
public enum DefaultEntryKind {
  GROUP_TYPE("Group Type"),
  NET_TYPE("Net Type"),
  BAND("Band");

  private final String label;
}
