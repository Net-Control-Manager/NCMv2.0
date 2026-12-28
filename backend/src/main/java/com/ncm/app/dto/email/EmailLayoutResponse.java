package com.ncm.app.dto.email;

import java.time.Instant;

public record EmailLayoutResponse(
    String htmlLayout, String textLayout, long version, Instant updatedAt) {}
