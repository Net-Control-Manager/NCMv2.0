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
  GROUP_INFORMATION_CHANGED("Group's information changed"),
  GROUP_FREQUENCIES_CHANGED("Group's frequencies changed"),
  GROUP_LOGO_CHANGED("Group's logo changed"),
  GROUP_LOGO_REMOVED("Group's logo removed"),
  GROUP_MANAGER_ADDED("Manager of a Group added"),
  GROUP_MANAGER_INVITED("Manager of a Group invited"),
  GROUP_MANAGER_REMOVED("Manager of a Group removed"),
  GROUP_INVITATION_WITHDRAWN("Invitation to a Group withdrawn"),
  GROUP_INVITATION_ACCEPTED("Invitation to a Group accepted"),
  GROUP_INVITATION_DECLINED("Invitation to a Group declined"),
  ROLL_CALL_CREATED("Roll Call created"),
  ROLL_CALL_CHANGED("Roll Call changed"),
  ROLL_CALL_DELETED("Roll Call deleted"),
  NET_TEMPLATE_CREATED("Net Template created"),
  NET_TEMPLATE_CHANGED("Net Template changed"),
  NET_TEMPLATE_DELETED("Net Template deleted"),
  PREAMBLE_CREATED("Preamble created"),
  PREAMBLE_CHANGED("Preamble changed"),
  PREAMBLE_DELETED("Preamble deleted"),
  CLOSING_CREATED("Closing created"),
  CLOSING_CHANGED("Closing changed"),
  CLOSING_DELETED("Closing deleted");

  private final String label;
}
