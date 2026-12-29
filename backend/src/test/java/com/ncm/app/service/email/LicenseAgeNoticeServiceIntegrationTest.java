package com.ncm.app.service.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import com.ncm.IntegrationTest;
import com.ncm.TestAdmins;
import com.ncm.TestEmailKeys;
import com.ncm.TestLicenses;
import com.ncm.app.dao.license.LicenseRepository;
import com.ncm.app.model.license.LicenseType;
import com.ncm.app.service.license.LicenseAgeNoticeService;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** The email about an old license file. SMTP2Go is a mock. */
class LicenseAgeNoticeServiceIntegrationTest extends IntegrationTest {

  private final String email = UUID.randomUUID() + "@example.com";

  private final LicenseAgeNoticeService licenseAgeNoticeService;
  private final LicenseRepository licenseRepository;
  private final TestLicenses testLicenses;
  private final TestAdmins testAdmins;
  private final TestEmailKeys testEmailKeys;

  @MockitoBean private Smtp2GoClient smtp2GoClient;

  @Autowired
  LicenseAgeNoticeServiceIntegrationTest(
      LicenseAgeNoticeService licenseAgeNoticeService,
      LicenseRepository licenseRepository,
      TestLicenses testLicenses,
      TestAdmins testAdmins,
      TestEmailKeys testEmailKeys) {
    this.licenseAgeNoticeService = licenseAgeNoticeService;
    this.licenseRepository = licenseRepository;
    this.testLicenses = testLicenses;
    this.testAdmins = testAdmins;
    this.testEmailKeys = testEmailKeys;
  }

  @BeforeEach
  void addAdmins() throws Exception {
    testEmailKeys.set();
    testAdmins.addWithCompletedSetup("a-" + email, "password-for-tests");
    testAdmins.addWithCompletedSetup("b-" + email, "password-for-tests");
    doReturn("smtp2go-1").when(smtp2GoClient).send(any(), any());
  }

  @AfterEach
  void deleteEverything() {
    testLicenses.deleteAll();
  }

  @Test
  void AC16_everyAdminGetsOneEmailAboutAFileOlderThanThreeWeeks() {
    licenseRepository.saveFileDate(LicenseType.GMRS, Instant.parse("2025-03-02T12:00:00Z"));
    licenseRepository.saveFileDate(LicenseType.AMATEUR, daysAgo(20));

    licenseAgeNoticeService.reportOldFiles();

    assertThat(emailsTo("a-" + email)).hasSize(1);
    assertThat(emailsTo("b-" + email).getFirst().body().subject())
        .isEqualTo("The GMRS licenses are more than three weeks old");
    assertThat(emailsTo("b-" + email).getFirst().body().textBody()).contains("March 2, 2025");
  }

  @Test
  void AC16_eachLicenseTypeHasItsOwnEmail() {
    licenseRepository.saveFileDate(LicenseType.GMRS, daysAgo(22));
    licenseRepository.saveFileDate(LicenseType.AMATEUR, daysAgo(22));

    licenseAgeNoticeService.reportOldFiles();

    assertThat(emailsTo("a-" + email)).hasSize(2);
  }

  @Test
  void AC16_thereIsNoEmailBeforeTheFirstImport() {
    licenseAgeNoticeService.reportOldFiles();

    assertThat(emailsTo("a-" + email)).isEmpty();
  }

  @Test
  void AC16_theNextEmailComesOnlyAfterANewerFileBecameOldToo() {
    licenseRepository.saveFileDate(LicenseType.GMRS, daysAgo(40));
    licenseAgeNoticeService.reportOldFiles();
    clearInvocations(smtp2GoClient);

    licenseAgeNoticeService.reportOldFiles();
    assertThat(emailsTo("a-" + email)).as("the same file").isEmpty();

    licenseRepository.saveFileDate(LicenseType.GMRS, daysAgo(2));
    licenseAgeNoticeService.reportOldFiles();
    assertThat(emailsTo("a-" + email)).as("a new file").isEmpty();

    licenseRepository.saveFileDate(LicenseType.GMRS, daysAgo(22));
    licenseAgeNoticeService.reportOldFiles();
    assertThat(emailsTo("a-" + email)).as("the newer file is old").hasSize(1);
  }

  @Test
  void AC16_theEmailIsSentAgainIfNoAdminGotIt() {
    licenseRepository.saveFileDate(LicenseType.GMRS, daysAgo(22));
    doThrow(new EmailRefusedException("refused")).when(smtp2GoClient).send(any(), any());
    licenseAgeNoticeService.reportOldFiles();
    clearInvocations(smtp2GoClient);
    doReturn("smtp2go-1").when(smtp2GoClient).send(any(), any());

    licenseAgeNoticeService.reportOldFiles();

    assertThat(emailsTo("a-" + email)).hasSize(1);
  }

  @Test
  void AC16_aFileImportedWhileTheEmailWasSentIsStillReportedLater() {
    Instant reported = daysAgo(40);
    licenseRepository.saveFileDate(LicenseType.GMRS, daysAgo(22));

    licenseRepository.markAgeNoticeSent(LicenseType.GMRS, reported);
    licenseAgeNoticeService.reportOldFiles();

    assertThat(emailsTo("a-" + email)).hasSize(1);
  }

  /** Postgres stores microseconds. */
  private static Instant daysAgo(int days) {
    return Instant.now().minus(Duration.ofDays(days)).truncatedTo(ChronoUnit.MICROS);
  }

  private List<OutgoingEmail> emailsTo(String address) {
    ArgumentCaptor<OutgoingEmail> emails = ArgumentCaptor.forClass(OutgoingEmail.class);
    verify(smtp2GoClient, atLeast(0)).send(any(), emails.capture());
    return emails.getAllValues().stream()
        .filter(sent -> sent.details().to().contains(address))
        .toList();
  }
}
