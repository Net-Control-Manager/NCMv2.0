package com.ncm.app.service.login;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import com.ncm.AuthenticatorApp;
import com.ncm.IntegrationTest;
import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dto.login.TotpSetupResponse;
import com.ncm.app.exception.BusinessRuleException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class TotpServiceIntegrationTest extends IntegrationTest {

  private static final String EMAIL = "first+last@example.com";

  private final AccountName account = new AccountName(AccountKind.USER, UUID.randomUUID());
  private final AccountName otherAccount = new AccountName(AccountKind.USER, UUID.randomUUID());

  private final TotpService totpService;
  private final RecoveryCodeService recoveryCodeService;
  private final JdbcTemplate jdbcTemplate;

  @Autowired
  TotpServiceIntegrationTest(
      TotpService totpService, RecoveryCodeService recoveryCodeService, JdbcTemplate jdbcTemplate) {
    this.totpService = totpService;
    this.recoveryCodeService = recoveryCodeService;
    this.jdbcTemplate = jdbcTemplate;
  }

  @Test
  void AC9_aCodeWorksOnlyOnce() {
    AuthenticatorApp app = startSetup(account);
    totpService.confirmSetup(account, app.code());
    String code = app.nextCode();

    assertThat(totpService.useCode(account, code)).isTrue();
    assertThat(totpService.useCode(account, code)).isFalse();
  }

  @Test
  void AC9_theCodeThatTurnedTotpOnDoesNotWorkAgain() {
    AuthenticatorApp app = startSetup(account);
    String code = app.code();
    totpService.confirmSetup(account, code);

    assertThat(totpService.useCode(account, code)).isFalse();
  }

  @Test
  void AC9_aCodeSentManyTimesAtOnceWorksOnlyOnce() {
    AuthenticatorApp app = startSetup(account);
    totpService.confirmSetup(account, app.code());
    String code = app.nextCode();

    long accepted =
        IntStream.range(0, 20)
            .parallel()
            .filter(ignored -> totpService.useCode(account, code))
            .count();

    assertThat(accepted).isEqualTo(1);
  }

  @Test
  void AC9_aSpaceInTheMiddleIsAccepted() {
    AuthenticatorApp app = startSetup(account);
    totpService.confirmSetup(account, app.code());
    String code = app.nextCode();

    assertThat(totpService.useCode(account, code.substring(0, 3) + " " + code.substring(3)))
        .isTrue();
  }

  @Test
  void AC10_theSecretIsEncryptedInTheDatabase() {
    AuthenticatorApp app = startSetup(account);

    byte[] stored =
        jdbcTemplate.queryForObject(
            "SELECT ciphertext FROM totp_secret WHERE account_name = ?",
            byte[].class,
            account.toString());

    assertThat(new String(stored, StandardCharsets.ISO_8859_1)).doesNotContain(app.secret());
    // 28 characters of Base64 and a 16-byte tag: something else than the 20 secret bytes.
    assertThat(stored).hasSize(28 + 16);
  }

  @Test
  void AC10_aSecretCopiedToAnotherAccountDoesNotWork() {
    AuthenticatorApp app = startSetup(account);
    totpService.confirmSetup(account, app.code());
    jdbcTemplate.update(
        "UPDATE totp_secret SET account_name = ? WHERE account_name = ?",
        otherAccount.toString(),
        account.toString());

    assertThatIllegalStateException()
        .isThrownBy(() -> totpService.useCode(otherAccount, app.nextCode()));
  }

  @Test
  void AC11_turningOnTotpGivesTenRecoveryCodes() {
    List<String> codes = turnOnTotp();

    assertThat(new HashSet<>(codes)).hasSize(10);
    assertThat(codes).allMatch(code -> code.matches("([A-Z2-7]{4}-){3}[A-Z2-7]{4}"));
  }

  @Test
  void AC11_onlyHashesOfRecoveryCodesAreStored() {
    turnOnTotp();

    assertThat(
            jdbcTemplate.queryForList(
                "SELECT code_hash FROM recovery_code WHERE account_name = ?",
                String.class,
                account.toString()))
        .hasSize(10)
        .allMatch(hash -> hash.matches("[0-9a-f]{64}"));
  }

  @Test
  void AC11_eachRecoveryCodeWorksOnce() {
    List<String> codes = turnOnTotp();

    assertThat(codes).allMatch(code -> recoveryCodeService.useCode(account, code));
    assertThat(codes).noneMatch(code -> recoveryCodeService.useCode(account, code));
  }

  @Test
  void AC11_aRecoveryCodeMayBeTypedWithoutDashesAndInSmallLetters() {
    String code = turnOnTotp().getFirst();

    assertThat(
            recoveryCodeService.useCode(
                account, " " + code.replace("-", "").toLowerCase(Locale.ROOT)))
        .isTrue();
  }

  @Test
  void AC11_aRecoveryCodeWorksOnlyForItsOwnAccount() {
    String code = turnOnTotp().getFirst();

    assertThat(recoveryCodeService.useCode(otherAccount, code)).isFalse();
  }

  @Test
  void totpIsOnOnlyAfterARightCode() {
    AuthenticatorApp app = startSetup(account);

    assertThatExceptionOfType(BusinessRuleException.class)
        .isThrownBy(() -> totpService.confirmSetup(account, "000"))
        .extracting(BusinessRuleException::getCode)
        .isEqualTo("CODE_WRONG");
    assertThat(totpService.isOn(account)).isFalse();
    assertThat(totpService.useCode(account, app.code())).isFalse();

    totpService.confirmSetup(account, app.code());
    assertThat(totpService.isOn(account)).isTrue();
  }

  @Test
  void theOldAppWorksUntilTheNewOneIsConfirmed() {
    AuthenticatorApp oldApp = startSetup(account);
    List<String> oldRecoveryCodes = totpService.confirmSetup(account, oldApp.code()).codes();
    AuthenticatorApp newApp = startSetup(account);
    assertThat(totpService.useCode(account, oldApp.nextCode())).isTrue();

    totpService.confirmSetup(account, newApp.code());

    assertThat(totpService.useCode(account, oldApp.nextCode())).isFalse();
    assertThat(totpService.useCode(account, newApp.nextCode())).isTrue();
    assertThat(oldRecoveryCodes).noneMatch(code -> recoveryCodeService.useCode(account, code));
  }

  @Test
  void theSetupUriNamesTheAppAndTheEmail() {
    TotpSetupResponse setup = totpService.startSetup(account, EMAIL);

    assertThat(setup.setupUri())
        .isEqualTo(
            "otpauth://totp/NCM:first%2Blast%40example.com?secret="
                + setup.secret()
                + "&issuer=NCM");
  }

  private AuthenticatorApp startSetup(AccountName name) {
    return new AuthenticatorApp(totpService.startSetup(name, EMAIL).secret());
  }

  private List<String> turnOnTotp() {
    return totpService.confirmSetup(account, startSetup(account).code()).codes();
  }
}
