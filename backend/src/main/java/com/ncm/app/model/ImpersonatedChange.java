package com.ncm.app.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * What an Admin changed while acting as a User (spec A2.7 AC12). Fixed texts, so that no personal
 * data can get into the record.
 */
@Getter
@RequiredArgsConstructor
public enum ImpersonatedChange {
  PHONE_NUMBER("Phone number"),
  NIGHT_MODE("Night mode"),
  STATION_CLAIMED("Station claimed"),
  STATION_RELEASED("Station released"),
  STATION_CHOSEN("Station chosen"),
  STATION_DETAILS("Station details"),
  GROUP_CREATED("Group created"),
  GROUP_LOGO_CHANGED("Group's logo changed");

  private final String label;
}
