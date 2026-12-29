package com.ncm.app.service.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ncm.FccStandIn;
import com.ncm.IntegrationTest;
import com.ncm.TestAdmins;
import com.ncm.TestEmailKeys;
import com.ncm.TestLicenses;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.service.license.LicenseImportService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** The emails about a failed import, from the import itself. The FCC's stand-in answers 404. */
@ExtendWith(OutputCaptureExtension.class)
class AdminNoticeServiceIntegrationTest extends IntegrationTest {

  private static final String PASSWORD = "password-for-tests";

  private final String email = UUID.randomUUID() + "@example.com";

  private final LicenseImportService licenseImportService;
  private final TestAdmins testAdmins;
  private final TestEmailKeys testEmailKeys;
  private final TestLicenses testLicenses;
  private final JdbcTemplate jdbcTemplate;

  @MockitoBean private Smtp2GoClient smtp2GoClient;

  @Autowired
  AdminNoticeServiceIntegrationTest(
      LicenseImportService licenseImportService,
      TestAdmins testAdmins,
      TestEmailKeys testEmailKeys,
      TestLicenses testLicenses,
      JdbcTemplate jdbcTemplate) {
    this.licenseImportService = licenseImportService;
    this.testAdmins = testAdmins;
    this.testEmailKeys = testEmailKeys;
    this.testLicenses = testLicenses;
    this.jdbcTemplate = jdbcTemplate;
  }

  @BeforeEach
  void setKeys() throws Exception {
    FccStandIn.reset();
    testEmailKeys.set();
    when(smtp2GoClient.send(any(), any())).thenReturn("smtp2go-1");
  }

  @Test
  void AC15_everyActiveAdminIsToldTheLicenseTypeAndTheReason() {
    testAdmins.addWithCompletedSetup("a-" + email, PASSWORD);
    testAdmins.addWithCompletedSetup("b-" + email, PASSWORD);

    importLicenses();

    assertThat(emailsTo("a-" + email)).hasSize(2);
    assertThat(emailsTo("b-" + email))
        .extracting(sent -> sent.body().textBody())
        .satisfiesExactlyInAnyOrder(
            text ->
                assertThat(text)
                    .contains("file of Amateur licenses", "Reason: The FCC", "HTTP 404"),
            text -> assertThat(text).contains("file of GMRS licenses", "HTTP 404"));
    assertThat(emailsTo("b-" + email))
        .allSatisfy(sent -> assertThat(sent.details().to()).hasSize(1));
  }

  @Test
  void AC15_removedAdminsAndOpenInvitationsGetNothing() {
    AccountName removed = testAdmins.addWithCompletedSetup("removed-" + email, PASSWORD);
    jdbcTemplate.update("UPDATE admin_account SET is_deleted = true WHERE id = ?", removed.id());
    testAdmins.add("invited-" + email, PASSWORD);
    testAdmins.addWithCompletedSetup("active-" + email, PASSWORD);

    importLicenses();

    assertThat(emailsTo("active-" + email)).isNotEmpty();
    assertThat(emailsTo("removed-" + email)).isEmpty();
    assertThat(emailsTo("invited-" + email)).isEmpty();
  }

  @Test
  void AC15_aFailedEmailIsLoggedWithoutTheAddressAndDoesNotStopTheRest(CapturedOutput log) {
    testAdmins.addWithCompletedSetup("a-" + email, PASSWORD);
    testAdmins.addWithCompletedSetup("b-" + email, PASSWORD);
    when(smtp2GoClient.send(any(), any()))
        .thenAnswer(call -> {
          OutgoingEmail sent = call.getArgument(1);
          if (sent.details().to().contains("a-" + email)) {
            throw new EmailRefusedException("refused " + email);
          }
          return "smtp2go-1";
        });

    importLicenses();

    assertThat(emailsTo("b-" + email)).hasSize(2);
    assertThat(log)
        .contains("The email fcc-license-import-failed to an Admin failed")
        .doesNotContain(email);
  }

  private void importLicenses() {
    assertThat(licenseImportService.startImport()).isTrue();
    testLicenses.awaitImportEnd();
  }

  private List<OutgoingEmail> emailsTo(String address) {
    ArgumentCaptor<OutgoingEmail> emails = ArgumentCaptor.forClass(OutgoingEmail.class);
    verify(smtp2GoClient, atLeastOnce()).send(any(), emails.capture());
    return emails.getAllValues().stream()
        .filter(sent -> sent.details().to().contains(address))
        .toList();
  }
}
