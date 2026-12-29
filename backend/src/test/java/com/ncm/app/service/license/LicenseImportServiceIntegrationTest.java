package com.ncm.app.service.license;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.ncm.FccStandIn;
import com.ncm.IntegrationTest;
import com.ncm.TestLicenseFile;
import com.ncm.TestLicenses;
import java.util.concurrent.CountDownLatch;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class LicenseImportServiceIntegrationTest extends IntegrationTest {

  private final LicenseImportService licenseImportService;
  private final TestLicenses testLicenses;

  @Autowired
  LicenseImportServiceIntegrationTest(
      LicenseImportService licenseImportService, TestLicenses testLicenses) {
    this.licenseImportService = licenseImportService;
    this.testLicenses = testLicenses;
  }

  @BeforeEach
  @AfterEach
  void deleteLicenses() {
    FccStandIn.reset();
    testLicenses.awaitImportEnd();
    testLicenses.deleteAll();
  }

  @Test
  void AC13_aSecondImportDoesNotStartWhileOneIsRunning() {
    FccStandIn.serve(FccStandIn.GMRS, TestLicenseFile.gmrs(3));
    CountDownLatch answer = FccStandIn.hold();

    assertThat(licenseImportService.startImport()).isTrue();
    assertThat(licenseImportService.startImport()).isFalse();
    assertThat(testLicenses.countGmrs()).isZero();

    answer.countDown();
    await().untilAsserted(() -> assertThat(testLicenses.countGmrs()).isEqualTo(3));
  }

  @Test
  void AC13_anImportCanStartAgainAfterOneThatFailed() {
    assertThat(licenseImportService.startImport()).isTrue();

    await().until(licenseImportService::startImport);
  }
}
