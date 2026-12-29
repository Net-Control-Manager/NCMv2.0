package com.ncm.app.dto;

/**
 * The External Service Keys an Admin may set (specs A1.3 §3.2, A2.4 AC1). No other key can be
 * stored.
 */
public enum ExternalServiceKeyName {
  SMTP2GO_API_KEY,
  SMTP2GO_SENDER_ADDRESS,
  TOMTOM_API_KEY,
  WHAT3WORDS_API_KEY
}
