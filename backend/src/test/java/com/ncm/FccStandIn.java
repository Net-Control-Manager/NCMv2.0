package com.ncm;

import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;

/** Takes the place of the FCC's download server, so no test ever contacts it. Answers 404 first. */
public final class FccStandIn {

  public static final String AMATEUR = "/l_amat.zip";
  public static final String GMRS = "/l_gmrs.zip";

  private static final Map<String, byte[]> FILES = new ConcurrentHashMap<>();
  private static final Map<String, Long> ZEROS = new ConcurrentHashMap<>();
  private static final String URL = StandInServer.start(FccStandIn::answer);

  private static volatile CountDownLatch open = new CountDownLatch(0);

  private FccStandIn() {}

  public static String url() {
    return URL;
  }

  public static void serve(String path, byte[] file) {
    FILES.put(path, file);
  }

  public static void serve(String path, TestLicenseFile file) {
    serve(path, file.toZip());
  }

  /** For a file that is too large to keep in memory. */
  public static void serveZeros(String path, long bytes) {
    ZEROS.put(path, bytes);
  }

  /** Requests now wait until the returned latch is counted down. */
  public static CountDownLatch hold() {
    open = new CountDownLatch(1);
    return open;
  }

  /** Forgets every file, and lets waiting requests go. */
  public static void reset() {
    open.countDown();
    FILES.clear();
    ZEROS.clear();
  }

  private static void answer(HttpExchange exchange) throws IOException {
    try (exchange) {
      open.await();
      Long zeros = ZEROS.get(exchange.getRequestURI().getPath());
      if (zeros != null) {
        answerZeros(exchange, zeros);
        return;
      }
      byte[] file = FILES.get(exchange.getRequestURI().getPath());
      exchange.sendResponseHeaders(file == null ? 404 : 200, file == null ? -1 : file.length);
      if (file != null) {
        exchange.getResponseBody().write(file);
      }
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
    }
  }

  private static void answerZeros(HttpExchange exchange, long bytes) throws IOException {
    exchange.sendResponseHeaders(200, bytes);
    byte[] block = new byte[1024 * 1024];
    for (long left = bytes; left > 0; left -= block.length) {
      exchange.getResponseBody().write(block, 0, (int) Math.min(left, block.length));
    }
  }
}
