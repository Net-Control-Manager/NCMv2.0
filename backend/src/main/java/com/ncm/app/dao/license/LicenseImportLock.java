package com.ncm.app.dao.license;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessResourceFailureException;

/**
 * The right to run an import, held by a database connection of its own. If NCM stops, Postgres
 * notices that the connection is gone and frees the lock. Any thread may close it.
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public class LicenseImportLock implements AutoCloseable {

  private final Connection connection;

  @Override
  public void close() {
    try (connection;
        Statement statement = connection.createStatement()) {
      statement.execute("SELECT pg_advisory_unlock_all()");
    } catch (SQLException exception) {
      throw new DataAccessResourceFailureException("The import lock wasn't released", exception);
    }
  }
}
