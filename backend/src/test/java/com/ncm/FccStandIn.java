package com.ncm;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

/** Takes the place of the FCC's download server, so no test ever contacts it. Answers 404 first. */
public final class FccStandIn {

  public static final String AMATEUR = "/l_amat.zip";
  public static final String GMRS = "/l_gmrs.zip";

  private static final Map<String, byte[]> FILES = new ConcurrentHashMap<>();
  private static final HttpServer SERVER = start();

  private static volatile CountDownLatch open = new CountDownLatch(0);

  private FccStandIn() {}

  public static String url() {
    return "http://localhost:" + SERVER.getAddress().getPort();
  }

  public static void serve(String path, byte[] file) {
    FILES.put(path, file);
  }

  public static void serve(String path, TestLicenseFile file) {
    serve(path, file.toZip());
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
  }

  private static HttpServer start() {
    try {
      HttpServer server =
          HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
      server.createContext("/", FccStandIn::answer);
      server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
      server.start();
      return server;
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
  }

  private static void answer(HttpExchange exchange) throws IOException {
    try (exchange) {
      open.await();
      byte[] file = FILES.get(exchange.getRequestURI().getPath());
      exchange.sendResponseHeaders(file == null ? 404 : 200, file == null ? -1 : file.length);
      if (file != null) {
        exchange.getResponseBody().write(file);
      }
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
    }
  }
}
