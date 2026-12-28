package com.ncm.app.service.login;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.login.RecoveryCodeRepository;
import com.ncm.app.util.Base32;
import com.ncm.app.util.Sha256;
import java.security.SecureRandom;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One-use codes for someone who lost their authenticator app (spec A2.1 AC11). */
@Service
@RequiredArgsConstructor
public class RecoveryCodeService {

  private static final int NUMBER_OF_CODES = 10;

  /** 80 random bits: too many to guess, even for someone who has the stored hashes. */
  private static final int CODE_BYTES = 10;

  private static final String GROUPS_OF_FOUR = "(?<=\\G.{4})(?=.)";

  private final RecoveryCodeRepository recoveryCodeRepository;
  private final SecureRandom random = new SecureRandom();

  /** A2.1 AC11: gives 10 new codes and stores only their hashes. Earlier codes stop working. */
  @Transactional
  public List<String> replaceCodes(AccountName account) {
    List<String> codes = Stream.generate(this::newCode).limit(NUMBER_OF_CODES).toList();
    recoveryCodeRepository.replaceCodes(
        account.toString(), codes.stream().map(code -> hashOf(account, code)).toList());
    return codes;
  }

  /** A2.1 AC11: a code works once. Returns false if it is wrong or already used. */
  @Transactional
  public boolean useCode(AccountName account, String code) {
    return recoveryCodeRepository.deleteCode(account.toString(), hashOf(account, code));
  }

  @Transactional
  public void deleteCodes(AccountName account) {
    recoveryCodeRepository.deleteCodes(account.toString());
  }

  private String newCode() {
    byte[] bytes = new byte[CODE_BYTES];
    random.nextBytes(bytes);
    return Base32.encode(bytes).replaceAll(GROUPS_OF_FOUR, "-");
  }

  /** People may type the code without dashes, with spaces, or in small letters. */
  private static String hashOf(AccountName account, String code) {
    String plainCode = code.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    return Sha256.hexOf(account + " " + plainCode);
  }
}
