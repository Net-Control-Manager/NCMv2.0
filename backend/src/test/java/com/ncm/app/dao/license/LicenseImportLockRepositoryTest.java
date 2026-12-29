package com.ncm.app.dao.license;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;

/** Only the error that no real database gives on request. */
class LicenseImportLockRepositoryTest {

  private final DataSource dataSource = mock(DataSource.class);
  private final Connection connection = mock(Connection.class);

  @Test
  void AC13_aFailedCheckOfTheLockGivesItsConnectionBack() throws SQLException {
    when(dataSource.getConnection()).thenReturn(connection);
    when(connection.createStatement()).thenThrow(new SQLException("timeout"));

    assertThatExceptionOfType(DataAccessResourceFailureException.class)
        .isThrownBy(() -> new LicenseImportLockRepository(dataSource).tryLock());

    verify(connection).close();
  }
}
