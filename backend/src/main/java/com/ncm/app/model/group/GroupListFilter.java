package com.ncm.app.model.group;

/**
 * Which Groups to find.
 *
 * @param text part of the name of the Group or of a manager
 * @param partOfCallsign as {@code Callsigns.normalize} writes it
 * @param partOfEmail as {@code EmailAddresses.normalize} writes it
 * @param groupType the whole name, or null for all
 * @param isDeleted null for both
 * @param isWithoutActiveManager null for both
 */
public record GroupListFilter(
    String text,
    String partOfCallsign,
    String partOfEmail,
    String groupType,
    Boolean isDeleted,
    Boolean isWithoutActiveManager) {

  /** Masked, because it holds personal data. */
  @Override
  public String toString() {
    return "GroupListFilter[****]";
  }
}
