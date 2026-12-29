package com.ncm.app.model.license;

import com.ncm.app.util.Sha256;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What a Station copies from an active FCC license (spec A2.4 §3.2).
 *
 * @param entityName a club has only this name
 * @param street empty if the license has only a PO box
 * @param frn the FCC's number of the licensee, the same on all of their licenses
 * @param isDamaged whether its name and address couldn't be read, and are empty
 */
public record License(
    LicenseType type,
    long fccId,
    String callsign,
    String entityName,
    String firstName,
    String lastName,
    String street,
    String city,
    String state,
    String zip,
    String frn,
    boolean isDamaged) {

  public boolean isOfClub() {
    return firstName == null && lastName == null;
  }

  /** Changes if anything changes that a Station copies, except the callsign. */
  public String detailsHash() {
    return hashOf(entityName, firstName, lastName, street, city, state, zip, frn);
  }

  /** Changes only if the address does. */
  public String addressHash() {
    return hashOf(street, city, state, zip);
  }

  private static String hashOf(String... values) {
    return Sha256.hexOf(
        Stream.of(values)
            .map(value -> Objects.requireNonNullElse(value, ""))
            .collect(Collectors.joining("\n")));
  }

  /** Masked, because it holds a name and an address. */
  @Override
  public String toString() {
    return "License[****]";
  }
}
