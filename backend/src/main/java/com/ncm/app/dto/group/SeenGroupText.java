package com.ncm.app.dto.group;

import java.util.UUID;

/** A Preamble or Closing as the User saw it. */
public record SeenGroupText(UUID id, long version) {}
