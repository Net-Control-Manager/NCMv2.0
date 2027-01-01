package com.ncm.app.model.group;

import java.util.UUID;

/** That a Group has a logo, and which one, without the picture. */
public record ListedGroupLogo(UUID groupId, UUID version) {}
