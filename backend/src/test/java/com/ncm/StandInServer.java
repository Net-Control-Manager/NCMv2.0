package com.ncm;

import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

/** A local web server that takes the place of an external service. */
final class StandInServer {

  private StandInServer() {}

  /** Returns its base address. The server runs until the tests end. */
  static String start(HttpHandler answer) {
    try {
      HttpServer server =
          HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
      server.createContext("/", answer);
      server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
      server.start();
      return "http://localhost:" + server.getAddress().getPort();
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
  }
}
