package com.ncm.app.service.account;

import com.ncm.app.config.SiteSettings;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.account.OneUseLinkRepository;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.account.UsedLink;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.model.account.LinkPurpose;
import com.ncm.app.model.account.OneUseLink;
import com.ncm.app.util.Sha256;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Links in emails that work once and for a limited time (spec A2.2 §3.2). */
@Service
@RequiredArgsConstructor
public class OneUseLinkService {

  static final String LINK_INVALID = "LINK_INVALID";

  private static final int TOKEN_BYTES = 32;

  private final OneUseLinkRepository oneUseLinkRepository;
  private final SiteSettings siteSettings;
  private final SecureRandom random = new SecureRandom();

  /**
   * Returns the full address of a new link and stores only its token's hash. Cancels the holder's
   * earlier link, except for sign-up. Browsers don't send the part after {@code #}, so the token
   * never reaches a server log.
   *
   * @param holder an account name, or the email address of someone who has no account yet
   */
  @Transactional
  public SecretValue createLink(LinkPurpose purpose, String holder) {
    return saveNewLink(purpose, holder, null);
  }

  /** Like {@link #createLink}, for the address that the account gets when the link is opened. */
  @Transactional
  public SecretValue createEmailChangeLink(String accountName, String newEmail) {
    return saveNewLink(LinkPurpose.EMAIL_CHANGE, accountName, newEmail);
  }

  /** Like {@link #createEmailChangeLink}, for an Admin. */
  @Transactional
  public SecretValue createAdminEmailChangeLink(AccountName admin, String newEmail) {
    return saveNewLink(LinkPurpose.ADMIN_EMAIL_CHANGE, admin.toString(), newEmail);
  }

  /**
   * Uses up a link, or refuses one that is unknown, used, cancelled or too old. Only inside the
   * transaction that makes the change, so a failed change doesn't cost the person their link.
   */
  @Transactional(propagation = Propagation.MANDATORY)
  public UsedLink useLink(LinkPurpose purpose, SecretValue token) {
    return oneUseLinkRepository
        .deleteWorking(Sha256.hexOf(token.value()), purpose, Instant.now())
        .map(link -> new UsedLink(link.holder(), link.newEmail()))
        .orElseThrow(OneUseLinkService::linkInvalid);
  }

  /** Cancels the holder's link for this purpose, if there is one. */
  @Transactional
  public void cancelLink(LinkPurpose purpose, String holder) {
    oneUseLinkRepository.delete(purpose, holder);
  }

  /** Also for a link whose account may no longer use it, so the answer doesn't say why. */
  static BusinessRuleException linkInvalid() {
    return new BusinessRuleException(LINK_INVALID, "This link no longer works. Ask for a new one.");
  }

  /** Links that no longer work (spec A2.2 §3.2) aren't kept. */
  @Transactional
  public void deleteExpiredLinks() {
    oneUseLinkRepository.deleteExpired(Instant.now());
  }

  private SecretValue saveNewLink(LinkPurpose purpose, String holder, String newEmail) {
    byte[] bytes = new byte[TOKEN_BYTES];
    random.nextBytes(bytes);
    String token = HexFormat.of().formatHex(bytes);
    Instant expiresAt = Instant.now().plus(purpose.getLifetime());
    oneUseLinkRepository.saveLatest(
        new OneUseLink(Sha256.hexOf(token), purpose, holder, newEmail, expiresAt));
    return new SecretValue(siteSettings.addressOf(purpose.getPage()) + "#" + token);
  }
}
