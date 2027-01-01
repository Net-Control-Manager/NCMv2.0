package com.ncm.app.service.group;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.service.account.AccountEmailService;
import com.ncm.app.service.account.UserAccountService;
import com.ncm.app.service.email.BackgroundEmailService;
import com.ncm.app.service.email.EmailLimitService;
import com.ncm.app.service.email.LimitedEmail;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

/**
 * How a manager deletes a Group (spec A3.3 AC7). Has no transaction, because the emails are sent
 * after the change is saved (decision 0003).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GroupDeletionService {

  private final GroupService groupService;
  private final UserAccountService userAccountService;
  private final AccountEmailService accountEmailService;
  private final EmailLimitService emailLimitService;
  private final BackgroundEmailService backgroundEmailService;

  /** Never by an Admin who acts as the User. The deletion stands even if an email fails. */
  @PreAuthorize("@accessRules.userWithRecentLogin()")
  public void deleteGroup(UUID groupId) {
    AccountName user = AccountSessions.requireCurrentAccount();
    List<AccountName> others = groupService.markDeleted(groupId);
    log.info("Group {} deleted by User {}", groupId, user.id());
    Stream<Runnable> emails = others.stream().map(manager -> () -> sendNotice(manager));
    backgroundEmailService.sendAllInBackground(emails.toList());
  }

  /**
   * The limit keeps someone from filling an inbox with Groups that they add a User to and delete.
   */
  private void sendNotice(AccountName manager) {
    emailLimitService
        .countEmail(LimitedEmail.GROUP_DELETED_NOTICE, manager.id().toString())
        .ifPresent(counted ->
            emailLimitService.send(
                counted,
                () ->
                    accountEmailService.sendGroupDeletedNotice(
                        userAccountService.getEmail(manager))));
  }
}
