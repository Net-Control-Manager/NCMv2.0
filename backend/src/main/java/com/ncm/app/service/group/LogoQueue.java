package com.ncm.app.service.group;

import com.ncm.app.exception.BusinessRuleException;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/**
 * Logos are made one at a time, because a large photo can need more than 100 MB while it is
 * decoded. Each upload that waits keeps a thread of the server, so only a few may wait, and not for
 * long. Otherwise hostile uploads could stop NCM for everyone (spec A3.2 §6).
 */
@Component
class LogoQueue {

  /** With the one whose turn it is. */
  static final int MAX_UPLOADS = 5;

  private static final int MAX_WAIT_SECONDS = 3;

  private final Semaphore places = new Semaphore(MAX_UPLOADS);
  private final Semaphore turn = new Semaphore(1, true);

  /**
   * Makes a logo as soon as it is its turn, or refuses. Read the file only in {@code making}, so
   * that no file is in memory while it waits.
   */
  byte[] makeInTurn(Supplier<byte[]> making) {
    if (!places.tryAcquire()) {
      throw busy();
    }
    try {
      return waitAndMake(making);
    } finally {
      places.release();
    }
  }

  private byte[] waitAndMake(Supplier<byte[]> making) {
    if (!isTurnReached()) {
      throw busy();
    }
    try {
      return making.get();
    } finally {
      turn.release();
    }
  }

  private boolean isTurnReached() {
    try {
      return turn.tryAcquire(MAX_WAIT_SECONDS, TimeUnit.SECONDS);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      return false;
    }
  }

  private static BusinessRuleException busy() {
    return new BusinessRuleException(
        "LOGO_BUSY", "NCM is busy with other logos. Try again in a moment.");
  }
}
