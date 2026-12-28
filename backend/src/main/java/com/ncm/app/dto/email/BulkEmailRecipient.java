package com.ncm.app.dto.email;

import java.util.Map;

/** One recipient of a bulk send, with the values their copy of the template is filled with. */
public record BulkEmailRecipient(String address, Map<String, ?> values) {}
