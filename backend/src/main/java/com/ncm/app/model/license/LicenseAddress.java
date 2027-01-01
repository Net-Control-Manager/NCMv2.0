package com.ncm.app.model.license;

import java.util.Locale;
import java.util.Objects;

/**
 * The address on an active FCC license, to check a claim (spec A2.5 AC1, AC2).
 *
 * @param street empty if the license has only a PO box
 * @param poBox usually only its number
 */
public record LicenseAddress(long fccId, String street, String poBox) {

  /**
   * AC2: capitals, spaces and punctuation don't matter. Compares the PO box only if there is no
   * street. Nothing matches a license without any address.
   */
  public boolean matches(String address) {
    String licensed = simplify(street);
    String given = simplify(address);
    if (licensed.isEmpty()) {
      licensed = withoutBoxLabel(simplify(poBox));
      given = withoutBoxLabel(given);
    }
    return !licensed.isEmpty() && licensed.equals(given);
  }

  private static String simplify(String text) {
    return Objects.requireNonNullElse(text, "")
        .toUpperCase(Locale.ROOT)
        .replaceAll("[^\\p{L}\\p{N}]", "");
  }

  private static String withoutBoxLabel(String poBox) {
    return poBox.replaceFirst("^(PO)?BOX", "");
  }

  /** Masked, because it holds an address. */
  @Override
  public String toString() {
    return "LicenseAddress[****]";
  }
}
