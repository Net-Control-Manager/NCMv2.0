package com.ncm.app.service;

import com.ncm.app.exception.BusinessRuleException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** By which fields a visitor may sort a list. */
public final class SortRules {

  static final String SORT_UNKNOWN = "SORT_UNKNOWN";

  private SortRules() {}

  /**
   * For a query in SQL, where a column has another name than its field in the API. Refuses any
   * field that has no column here.
   *
   * @param uniqueColumn different in each row, so no row is on two pages or on none
   */
  public static Pageable sortedPageOfColumns(
      Pageable requested, Map<String, String> columnsByField, String uniqueColumn) {
    Pageable allowed = sortedPage(requested, columnsByField.keySet(), uniqueColumn);
    List<Sort.Order> orders =
        allowed.getSort().stream()
            .map(order ->
                order.withProperty(columnsByField.getOrDefault(order.getProperty(), uniqueColumn)))
            .toList();
    return PageRequest.of(allowed.getPageNumber(), allowed.getPageSize(), Sort.by(orders));
  }

  /**
   * Refuses any field that isn't allowed.
   *
   * @param uniqueField different in each row, so no row is on two pages or on none
   */
  public static Pageable sortedPage(
      Pageable requested, Set<String> allowedFields, String uniqueField) {
    if (!requested.getSort().stream()
        .map(Sort.Order::getProperty)
        .allMatch(allowedFields::contains)) {
      throw new BusinessRuleException(SORT_UNKNOWN, "This list can't be sorted by that field.");
    }
    Sort sort = requested.getSort().and(Sort.by(uniqueField));
    return PageRequest.of(requested.getPageNumber(), requested.getPageSize(), sort);
  }
}
