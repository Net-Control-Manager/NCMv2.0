package com.ncm.app.service.systemstatus;

import com.ncm.app.exception.ExceptionSummary;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.TransactionException;

/**
 * Records that will be stored in the background, so that a slow or missing database never slows or
 * stops NCM (spec A2.7 AC20), and so that no rollback takes them along.
 */
@Slf4j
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

  /** If the database is away, everything stays here for the next call. */
  synchronized void storeAll(BatchStore<T> store) {
    boolean isStored = true;
    while (isStored && (!records.isEmpty() || lostCount.get() > 0)) {
      isStored = storeNextBatch(store);
    }
  }

  private boolean storeNextBatch(BatchStore<T> store) {
    List<T> batch = records.stream().limit(BATCH_SIZE).toList();
    int lost = lostCount.get();
    try {
      store.store(batch, lost);
      remove(batch.size());
      lostCount.addAndGet(-lost);
      return true;
    } catch (DataIntegrityViolationException exception) {
      // The database would refuse them again, and they would hold up all later ones.
      remove(batch.size());
      lostCount.addAndGet(batch.size());
      logFailure(exception);
    } catch (DataAccessException | TransactionException exception) {
      logFailure(exception);
    }
    return false;
  }

  private void remove(int count) {
    for (int index = 0; index < count; index++) {
      records.remove();
    }
  }

  private static void logFailure(RuntimeException exception) {
    log.warn("Records weren't stored: {}", ExceptionSummary.withoutMessages(exception));
  }

  @FunctionalInterface
  interface BatchStore<T> {

    /**
     * Stores all or nothing.
     *
     * @param lostCount how many were lost since the last call, for a note about them
     */
    void store(List<T> batch, int lostCount);
  }
}
