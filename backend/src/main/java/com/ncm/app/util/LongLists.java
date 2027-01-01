package com.ncm.app.util;

import java.util.List;

public final class LongLists {

  private LongLists() {}

  /**
   * Cuts off what goes far beyond the limit of a list in a request. One entry too many stays, so
   * the list is still refused, but nobody checks hundreds of thousands of entries first.
   */
  public static <T> List<T> cutBeyond(int limit, List<T> list) {
    return list == null || list.size() <= limit ? list : list.subList(0, limit + 1);
  }
}
