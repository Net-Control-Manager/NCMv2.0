package com.ncm.app.dao.license;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;
import javax.sql.DataSource;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.stereotype.Repository;

/** Lets only one license import run at a time, also if there is more than one backend (AC13). */
@Repository
@RequiredArgsConstructor
public class LicenseImportLockRepository {

  /** Any number will do, as long as nothing else in this database uses it for a lock. */
  private static final String TRY_LOCK = "SELECT pg_try_advisory_lock(2003)";

  private final DataSource dataSource;

  /** Empty if an import is running. Close the lock when the import ends. */
  public Optional<LicenseImportLock> tryLock() {
    try {
      return lockWith(dataSource.getConnection());
    } catch (SQLException exception) {
      throw new DataAccessResourceFailureException("The import lock can't be checked", exception);
    }
  }

  /** Closes the connection unless it holds the lock, also after an error. */
  private static Optional<LicenseImportLock> lockWith(Connection connection) throws SQLException {
    boolean isLocked = false;
    try {
      isLocked = isLockedBy(connection);
      return isLocked ? Optional.of(new LicenseImportLock(connection)) : Optional.empty();
    } finally {
      if (!isLocked) {
        connection.close();
      }
    }
  }

  private static boolean isLockedBy(Connection connection) throws SQLException {
    try (Statement statement = connection.createStatement();
        ResultSet result = statement.executeQuery(TRY_LOCK)) {
      return result.next() && result.getBoolean(1);
    }
  }
}
