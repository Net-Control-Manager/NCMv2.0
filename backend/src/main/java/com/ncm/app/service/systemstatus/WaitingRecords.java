package com.ncm.app.service.systemstatus;

import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Records that will be stored in the background, so that a slow or missing database never slows or
 * stops NCM (spec A2.7 AC20). Any thread may add one, but only one at a time may remove them.
 */
class WaitingRecords<T> {

  /** Limits the memory that NCM needs while the database is away. */
  static final int CAPACITY = 2_000;

  private static final int BATCH_SIZE = 200;

  private final BlockingQueue<T> records = new LinkedBlockingQueue<>(CAPACITY);
  private final AtomicInteger lostCount = new AtomicInteger();

  /** Never waits: if there is no room, the record is only counted as lost. */
  void add(T record) {
    if (!records.offer(record)) {
      lostCount.incrementAndGet();
    }
  }

  /** The oldest ones. They stay here until they are removed, so a failed attempt loses nothing. */
  List<T> nextBatch() {
    return records.stream().limit(BATCH_SIZE).toList();
  }

  void removeStored(int count) {
    for (int index = 0; index < count; index++) {
      records.remove();
    }
  }

  /** For records that the database refuses, and would refuse again. */
  void removeRefused(int count) {
    removeStored(count);
    lostCount.addAndGet(count);
  }

  int lostCount() {
    return lostCount.get();
  }

  void removeFromLostCount(int count) {
    lostCount.addAndGet(-count);
  }
}
