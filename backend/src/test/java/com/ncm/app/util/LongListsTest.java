package com.ncm.app.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class LongListsTest {

  @Test
  void aListWithinTheLimitStaysAsItIs() {
    List<Integer> list = List.of(1, 2);

    assertThat(LongLists.cutBeyond(2, list)).isSameAs(list);
    assertThat(LongLists.cutBeyond(2, null)).isNull();
  }

  @Test
  void aLongerListStaysTooLong() {
    assertThat(LongLists.cutBeyond(2, Collections.nCopies(1000, 1))).hasSize(3);
  }
}
