package com.ncm.app.model.license;

import com.ncm.app.util.validators.CallsignValidator;
import java.util.function.Predicate;
import lombok.Getter;

/** The FCC licenses that NCM imports. The constant names are stored, so never rename one. */
public enum LicenseType {
  AMATEUR("Amateur", CallsignValidator::isAmateur),
  GMRS("GMRS", CallsignValidator::isGmrs);

  /** For the log and for emails. */
  @Getter private final String label;

  private final Predicate<String> callsignFormat;

  LicenseType(String label, Predicate<String> callsignFormat) {
    this.label = label;
    this.callsignFormat = callsignFormat;
  }

  public boolean allowsCallsign(String callsign) {
    return callsignFormat.test(callsign);
  }
}
