package com.ncm.app.dao.license;

import static org.assertj.core.api.Assertions.assertThat;

import com.ncm.IntegrationTest;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class LicenseStagingRepositoryIntegrationTest extends IntegrationTest {

  private final LicenseStagingRepository repository;
  private final JdbcTemplate jdbcTemplate;

  @Autowired
  LicenseStagingRepositoryIntegrationTest(
      LicenseStagingRepository repository, JdbcTemplate jdbcTemplate) {
    this.repository = repository;
    this.jdbcTemplate = jdbcTemplate;
  }

  @AfterEach
  void deleteRows() {
    repository.deleteAll();
  }

  @Test
  void AC8_savesEveryCharacterAsItIs() {
    String name = "\"Quoted\", \\N \\. O'Neil; Zoë";

    long copied =
        repository.copyRows(
            StagingTable.AMATEUR_DETAILS,
            Stream.of(
                Arrays.asList("1", "false", "E", null, name, ""),
                Arrays.asList("2", "true", null, null, null, null)));

    assertThat(copied).isEqualTo(2);
    assertThat(jdbcTemplate.queryForMap("SELECT * FROM amateur_details_staging WHERE fcc_id = 1"))
        .containsEntry("is_damaged", false)
        .containsEntry("operator_class", "E")
        .containsEntry("trustee_callsign", null)
        .containsEntry("trustee_name", name)
        .containsEntry("previous_callsign", "");
  }

  @Test
  void AC5_findsLicensesWithoutAHolder() {
    repository.copyRows(StagingTable.LICENSE, Stream.of(license("1"), license("2")));
    repository.copyRows(
        StagingTable.LICENSE_HOLDER,
        Stream.of(
            Arrays.asList(
                "2", "false", null, null, null, null, null, null, null, null, null, null, null,
                null)));

    assertThat(repository.countLicensesWithoutHolder()).isEqualTo(1);
  }

  private static List<String> license(String fccId) {
    return Arrays.asList(fccId, "WRAB00" + fccId, "ZA", "2020-03-09", null);
  }
}
