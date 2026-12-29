package com.ncm.app.service.license;

import static org.assertj.core.api.Assertions.assertThat;

import com.ncm.TestLicenseFile;
import com.ncm.app.model.license.LicenseType;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class LicenseRowsTest {

  private static final long FCC_ID = 123;

  @ParameterizedTest
  @CsvSource({"A, true", "E, false", "C, false", "T, false", "'', false"})
  void AC8_onlyActiveLicensesCount(String status, boolean isActive) {
    assertThat(LicenseRows.isActive(licenseRow("WRAB123", status))).isEqualTo(isActive);
  }

  @Test
  void AC8_readsALicense() {
    assertThat(LicenseRows.toLicense(LicenseType.GMRS, licenseRow("WRAB123", "A")))
        .hasValue(List.of("123", "WRAB123", "ZA", "2020-03-09", "2030-03-10"));
  }

  @Test
  void AC8_aLicenseMayHaveNoDates() {
    assertThat(LicenseRows.toLicense(LicenseType.AMATEUR, license(8, "", 9, "")))
        .hasValueSatisfying(row -> assertThat(row).endsWith("HA", null, null));
  }

  /** In the FCC's file, the extra fields come after the ones that NCM uses. */
  @Test
  void AC7_extraFieldsDoNotMatterInALicense() {
    String row = TestLicenseFile.licenseRow(FCC_ID, "WRAB123", "A", "ZA") + "|extra|";

    assertThat(LicenseRows.toLicense(LicenseType.GMRS, split(row))).isPresent();
  }

  @ParameterizedTest
  @ValueSource(strings = {"W1TST", "wrab123", "WRAB12", ""})
  void AC7_aLicenseWithAnInvalidCallsignIsNotUsed(String callsign) {
    assertThat(LicenseRows.toLicense(LicenseType.GMRS, licenseRow(callsign, "A"))).isEmpty();
  }

  @Test
  void AC7_aLicenseWithAnUnreadableIdServiceOrDateIsNotUsed() {
    assertThat(LicenseRows.toLicense(LicenseType.AMATEUR, license(2, "12x", 9, ""))).isEmpty();
    assertThat(LicenseRows.toLicense(LicenseType.AMATEUR, license(7, "", 9, ""))).isEmpty();
    assertThat(LicenseRows.toLicense(LicenseType.AMATEUR, license(8, "02/30/2020", 9, "")))
        .isEmpty();
    assertThat(LicenseRows.toLicense(LicenseType.AMATEUR, split("HD|1|||W1TST|A"))).isEmpty();
  }

  @Test
  void AC7_anUnusableLicenseKeepsItsIdAndAValidCallsign() {
    assertThat(LicenseRows.toUnreadableLicense(LicenseType.AMATEUR, license(9, "3/10/2030", 8, "")))
        .hasValue(List.of("123", "W1TST"));
    assertThat(LicenseRows.toUnreadableLicense(LicenseType.GMRS, licenseRow("WRAB12", "A")))
        .hasValue(Arrays.asList("123", null));
    assertThat(LicenseRows.toUnreadableLicense(LicenseType.GMRS, split("HD|123|||WRAB123|A")))
        .hasValue(List.of("123", "WRAB123"));
  }

  @Test
  void AC7_aUsableLicenseOrOneWithoutAnIdIsNotKeptAsUnreadable() {
    assertThat(LicenseRows.toUnreadableLicense(LicenseType.GMRS, licenseRow("WRAB123", "A")))
        .isEmpty();
    assertThat(LicenseRows.toUnreadableLicense(LicenseType.AMATEUR, license(2, "12x", 9, "")))
        .isEmpty();
  }

  @Test
  void AC8_readsTheHolder() {
    String row = TestLicenseFile.holderRow(FCC_ID, "WRAB123");

    assertThat(LicenseRows.toHolder(split(row)))
        .hasValue(
            List.of(
                "123",
                "false",
                "Example, Robin Q",
                "Robin",
                "Q",
                "Example",
                "Jr",
                "1 Test \"Road\"",
                "Testville",
                "mo",
                "640630001",
                "12",
                "Front desk",
                "0001234567"));
  }

  @Test
  void AC8_aTabInAnAddressBecomesASpaceAndSpacesAroundAreRemoved() {
    assertThat(LicenseRows.toHolder(holder(16, " 1 Test\tRoad\t")))
        .hasValueSatisfying(row -> assertThat(row).contains("1 Test Road"));
  }

  @Test
  void AC7_aHolderRowWithAnExtraFieldIsDamagedAndLeftEmpty() {
    assertDamaged(split(TestLicenseFile.holderRow(FCC_ID, "WRAB123") + "|"));
  }

  @Test
  void AC7_aHolderRowWithUnreadableCharactersIsDamagedAndLeftEmpty() {
    assertDamaged(holder(9, "Rob\uFFFDn"));
  }

  @Test
  void AC7_aRowWithoutAnIdBelongsToNobody() {
    assertThat(LicenseRows.toHolder(holder(2, ""))).isEmpty();
    assertThat(LicenseRows.toHolder(split(""))).isEmpty();
  }

  @Test
  void AC8_readsTheAmateurDetails() {
    String row = TestLicenseFile.amateurDetailsRow(FCC_ID, "W1TST");

    assertThat(LicenseRows.toAmateurDetails(split(row)))
        .hasValue(List.of("123", "false", "E", "K1TST", "Example, Alex", "KA1TST"));
  }

  private static void assertDamaged(String[] holder) {
    assertThat(LicenseRows.toHolder(holder))
        .hasValueSatisfying(row -> {
          assertThat(row).hasSize(14).startsWith("123", "true");
          assertThat(row.subList(2, 14)).isEqualTo(Collections.nCopies(12, null));
        });
  }

  private static String[] licenseRow(String callsign, String status) {
    return split(TestLicenseFile.licenseRow(FCC_ID, callsign, status, "ZA"));
  }

  /** An amateur license with two fields changed. */
  private static String[] license(int position, String value, int position2, String value2) {
    String[] fields = split(TestLicenseFile.licenseRow(FCC_ID, "W1TST", "A", "HA"));
    fields[position - 1] = value;
    fields[position2 - 1] = value2;
    return fields;
  }

  private static String[] holder(int position, String value) {
    Map<Integer, String> fields = TestLicenseFile.holderFields(FCC_ID, "WRAB123");
    fields.put(position, value);
    return split(TestLicenseFile.row(30, fields));
  }

  private static String[] split(String row) {
    return row.split("\\|", -1);
  }
}
