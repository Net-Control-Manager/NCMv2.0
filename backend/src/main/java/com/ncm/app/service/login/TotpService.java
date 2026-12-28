package com.ncm.app.service.login;

import com.ncm.app.config.SecretEncryption;
import com.ncm.app.config.SecretEncryption.EncryptedValue;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.login.TotpSecretRepository;
import com.ncm.app.dto.login.RecoveryCodesResponse;
import com.ncm.app.dto.login.TotpSetupResponse;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.util.Base32;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.OptionalLong;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriUtils;

/**
 * Codes from authenticator apps. Doesn't check who is calling: that is up to the service that
 * offers it, because an Admin's first login and a User's account page have different rules.
 */
@Service
@RequiredArgsConstructor
public class TotpService {

  public static final String CODE_WRONG = "CODE_WRONG";

  /** The length RFC 4226 recommends. */
  private static final int SECRET_BYTES = 20;

  private static final String SETUP_URI = "otpauth://totp/NCM:%s?secret=%s&issuer=NCM";

  private final TotpSecretRepository totpSecretRepository;
  private final RecoveryCodeService recoveryCodeService;
  private final SecretEncryption totpEncryption;
  private final SecureRandom random = new SecureRandom();

  /** A2.1 AC10: stores a new secret encrypted. It does nothing until {@link #confirmSetup}. */
  @Transactional
  public TotpSetupResponse startSetup(AccountName account, String email) {
    byte[] secret = new byte[SECRET_BYTES];
    random.nextBytes(secret);
    String name = account.toString();
    totpSecretRepository.savePending(
        name, totpEncryption.encrypt(name, Base64.getEncoder().encodeToString(secret)));
    String secretToType = Base32.encode(secret);
    String label = UriUtils.encode(email, StandardCharsets.UTF_8);
    return new TotpSetupResponse(secretToType, SETUP_URI.formatted(label, secretToType));
  }

  /**
   * Turns on the new secret after a right code, and gives new recovery codes (A2.1 AC11). An
   * earlier authenticator app and earlier recovery codes stop working. The session doesn't count as
   * confirmed by a code until the caller adds that with {@code AccountSessions.addCodeFactor()}.
   */
  @Transactional
  public RecoveryCodesResponse confirmSetup(AccountName account, String code) {
    String name = account.toString();
    long usedStep =
        totpSecretRepository
            .findPendingForUpdate(name)
            .map(secret -> matchingStep(name, secret, code))
            .orElseGet(OptionalLong::empty)
            .orElseThrow(() ->
                new BusinessRuleException(CODE_WRONG, "This code isn't right. Try the next one."));
    totpSecretRepository.activatePending(name, usedStep);
    return new RecoveryCodesResponse(recoveryCodeService.replaceCodes(account));
  }

  @Transactional(readOnly = true)
  public boolean isOn(AccountName account) {
    return totpSecretRepository.existsActive(account.toString());
  }

  /** A2.1 AC9: a code works once. Returns false for a wrong or used code, or if TOTP is off. */
  @Transactional
  public boolean useCode(AccountName account, String code) {
    String name = account.toString();
    OptionalLong step =
        totpSecretRepository
            .findActiveForUpdate(name)
            .map(secret -> matchingStep(name, secret, code))
            .orElseGet(OptionalLong::empty);
    return step.isPresent() && totpSecretRepository.useStep(name, step.getAsLong());
  }

  /** Also ends a setup that wasn't confirmed, and the recovery codes. Never for an Admin (AC5). */
  @Transactional
  public void turnOff(AccountName account) {
    totpSecretRepository.deleteSecrets(account.toString());
    recoveryCodeService.deleteCodes(account);
  }

  /** Authenticator apps show a code with a space in the middle, so spaces are ignored. */
  private OptionalLong matchingStep(String name, EncryptedValue encryptedSecret, String code) {
    byte[] secret = Base64.getDecoder().decode(totpEncryption.decrypt(name, encryptedSecret));
    return TotpCodes.matchingStep(secret, code.replaceAll("\\s", ""), Instant.now());
  }
}
