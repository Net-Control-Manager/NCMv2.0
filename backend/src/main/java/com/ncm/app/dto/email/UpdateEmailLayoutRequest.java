package com.ncm.app.dto.email;

/** New layout. {@code version} is the version the Admin edited (optimistic locking). */
public record UpdateEmailLayoutRequest(String htmlLayout, String textLayout, long version) {}
