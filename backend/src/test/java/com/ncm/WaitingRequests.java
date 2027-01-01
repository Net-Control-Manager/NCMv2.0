package com.ncm;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

/** Sends requests at the same time that change the same Group. */
@Component
@RequiredArgsConstructor
public class WaitingRequests {

  private final TestStations testStations;
  private final JdbcTemplate jdbcTemplate;
  private final TransactionTemplate transactionTemplate;

  /** All are in the middle of their work when the Group is unlocked. Returns their answers. */
  public List<Integer> sendAtOnce(Request... requests) {
    return sendDuring(() -> {}, requests);
  }

  /** {@code change} is made while all requests are in the middle of their work. */
  public List<Integer> sendDuring(Runnable change, Request... requests) {
    List<CompletableFuture<Integer>> started =
        transactionTemplate.execute(transaction -> {
          jdbcTemplate.queryForList("SELECT id FROM ncm_group FOR UPDATE");
          List<CompletableFuture<Integer>> waiting =
              Stream.of(requests)
                  .map(request -> CompletableFuture.supplyAsync(() -> statusOf(request)))
                  .toList();
          testStations.awaitWaitingLocks(requests.length);
          change.run();
          return waiting;
        });
    return started.stream().map(CompletableFuture::join).toList();
  }

  public static int statusOf(Request request) {
    try {
      return request.send().andReturn().getResponse().getStatus();
    } catch (Exception exception) {
      throw new IllegalStateException(exception);
    }
  }

  /** One request with MockMvc. */
  @FunctionalInterface
  public interface Request {

    ResultActions send() throws Exception;
  }
}
