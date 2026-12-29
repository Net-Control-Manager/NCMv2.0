package com.ncm.app.dao.license;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.postgresql.PGConnection;
import org.postgresql.copy.PGCopyOutputStream;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** The rows of the file being imported. Only one import at a time may use them. */
@Repository
@RequiredArgsConstructor
public class LicenseStagingRepository {

  private final JdbcTemplate jdbcTemplate;

  public void deleteAll() {
    for (StagingTable table : StagingTable.values()) {
      jdbcTemplate.update("DELETE FROM " + table.getTableName());
    }
  }

  /**
   * Adds the rows with {@code COPY}, because there are millions, and returns how many. After an
   * exception, some of them may have been saved.
   */
  public long copyRows(StagingTable table, Stream<List<String>> rows) {
    return jdbcTemplate.execute((Connection connection) -> copyRows(connection, table, rows));
  }

  public long countLicensesWithoutHolder() {
    return jdbcTemplate.queryForObject(
        """
        SELECT count(*) FROM license_staging license
        WHERE NOT EXISTS (
          SELECT 1 FROM license_holder_staging holder WHERE holder.fcc_id = license.fcc_id)
        """,
        Long.class);
  }

  private static long copyRows(Connection connection, StagingTable table, Stream<List<String>> rows)
      throws SQLException {
    String copy =
        "COPY %s (%s) FROM STDIN (FORMAT csv)".formatted(table.getTableName(), table.getColumns());
    try (Writer writer =
        new BufferedWriter(
            new OutputStreamWriter(
                new PGCopyOutputStream(connection.unwrap(PGConnection.class), copy),
                StandardCharsets.UTF_8))) {
      return writeRows(writer, rows.iterator());
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
  }

  private static long writeRows(Writer writer, Iterator<List<String>> rows) throws IOException {
    long count = 0;
    while (rows.hasNext()) {
      writer.write(csvLine(rows.next()));
      count++;
    }
    return count;
  }

  /** Every value is quoted, so none can be read as anything else. No quotes means null. */
  private static String csvLine(List<String> values) {
    return values.stream()
        .map(value -> value == null ? "" : '"' + value.replace("\"", "\"\"") + '"')
        .collect(Collectors.joining(",", "", "\n"));
  }
}
