package com.ncm.app.service.group;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.group.GroupInvitationResponse;
import com.ncm.app.dto.group.InviteManagerRequest;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.service.account.AccountEmailService;
import com.ncm.app.service.account.UserAccountService;
import com.ncm.app.service.email.BackgroundEmailService;
import com.ncm.app.service.email.CountedEmail;
import com.ncm.app.service.email.EmailLimitService;
import com.ncm.app.service.email.LimitedEmail;
import com.ncm.app.util.Callsigns;
import com.ncm.app.util.Texts;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

/**
 * How a Group gets further managers (spec A3.2 AC9 to AC12). Nothing here has a transaction,
 * because emails are sent after the change is saved (decision 0003).
 */
@Service
@RequiredArgsConstructor
public class GroupInvitationService {

  private final GroupAccessService groupAccessService;
  private final GroupManagerService groupManagerService;
  private final ManagerManagementService managerManagementService;
  private final GroupManagerRecordService groupManagerRecordService;
  private final UserAccountService userAccountService;
  private final AccountEmailService accountEmailService;
  private final EmailLimitService emailLimitService;
  private final BackgroundEmailService backgroundEmailService;

  @PreAuthorize("@accessRules.user()")
  public void inviteManager(UUID groupId, InviteManagerRequest request) {
    groupAccessService.requireManager(groupId);
    addOrInvite(
        groupId,
        request,
        new Steps(
            user -> groupManagerService.addManager(groupId, user),
            email -> groupManagerService.saveInvitation(groupId, email),
            email -> accountEmailService.sendGroupManagerNotice(email)));
  }

  /** A3.7 AC2: the same, with the same limits for each Admin as for each User. */
  @PreAuthorize("@accessRules.adminWithRecentCode()")
  public void inviteManagerAsAdmin(UUID groupId, InviteManagerRequest request) {
    addOrInvite(
        groupId,
        request,
        new Steps(
            user -> managerManagementService.addManager(groupId, user),
            email -> managerManagementService.saveInvitation(groupId, email),
            email -> accountEmailService.sendGroupManagerNoticeByAdmin(email)));
  }

  private void addOrInvite(UUID groupId, InviteManagerRequest request, Steps steps) {
    String callsign = Texts.stripToNull(request.callsign());
    if (callsign == null) {
      inviteByEmail(request.email(), steps);
    } else {
      addByCallsign(groupId, Callsigns.normalize(callsign), steps);
    }
  }

  /** AC11: the open invitations to the address of this User's account. */
  @PreAuthorize("@accessRules.user()")
  public List<GroupInvitationResponse> findInvitations() {
    return groupManagerRecordService.findInvitationsTo(
        userAccountService.getEmail(AccountSessions.requireCurrentAccount()));
  }

  @PreAuthorize("@accessRules.user()")
  public void acceptInvitation(UUID invitationId) {
    AccountName user = AccountSessions.requireCurrentAccount();
    groupManagerRecordService.acceptInvitation(
        invitationId, user, userAccountService.getEmail(user));
  }

  @PreAuthorize("@accessRules.user()")
  public void declineInvitation(UUID invitationId) {
    groupManagerRecordService.declineInvitation(
        invitationId, userAccountService.getEmail(AccountSessions.requireCurrentAccount()));
  }

  /**
   * AC10: never looks up whether the address has an account, so neither the answer nor its timing
   * can tell.
   */
  private void inviteByEmail(String email, Steps steps) {
    Counted counted = countWithinLimits(LimitedEmail.GROUP_INVITATION, email);
    runCounted(counted, () -> steps.saveInvitation().accept(email));
    sendInBackground(counted, () -> accountEmailService.sendGroupInvitation(email));
  }

  /**
   * AC9. The email is counted for the User and not for their address. Otherwise a full limit would
   * show that an address and a callsign belong together.
   */
  private void addByCallsign(UUID groupId, String callsign, Steps steps) {
    AccountName manager =
        userAccountService
            .findActiveUserWithCallsign(callsign)
            .orElseThrow(GroupInvitationService::callsignNotClaimed);
    groupManagerRecordService.requireNotManager(groupId, manager);
    Counted counted = countWithinLimits(LimitedEmail.GROUP_MANAGER_NOTICE, manager.id().toString());
    runCounted(counted, () -> steps.addManager().accept(manager));
    sendInBackground(
        counted, () -> steps.sendNotice().accept(userAccountService.getEmail(manager)));
  }

  /** AC12. Refused invitations don't count, and the answer doesn't say which limit it was. */
  private Counted countWithinLimits(LimitedEmail kind, String receiver) {
    AccountName inviter = AccountSessions.requireCurrentAccount();
    CountedEmail byInviter =
        emailLimitService
            .countEmail(LimitedEmail.GROUP_INVITATIONS_BY_USER, inviter.id().toString())
            .orElseThrow(GroupInvitationService::tooManyInvitations);
    CountedEmail toReceiver =
        emailLimitService
            .countEmail(kind, receiver)
            .orElseThrow(() -> {
              emailLimitService.takeBack(byInviter);
              return tooManyInvitations();
            });
    return new Counted(byInviter, toReceiver);
  }

  /** AC12: an email that fails doesn't undo anything, and doesn't count. */
  private void sendInBackground(Counted counted, Runnable email) {
    backgroundEmailService.sendInBackground(() -> runCounted(counted, email));
  }

  /** What fails doesn't count: neither a refused change, such as adding twice, nor its email. */
  private void runCounted(Counted counted, Runnable action) {
    emailLimitService.send(
        counted.byInviter(), () -> emailLimitService.send(counted.toReceiver(), action));
  }

  private static BusinessRuleException callsignNotClaimed() {
    return new BusinessRuleException(
        "CALLSIGN_NOT_CLAIMED",
        "No User has claimed this callsign. Try adding the person by email address.");
  }

  private static BusinessRuleException tooManyInvitations() {
    return new BusinessRuleException(
        "TOO_MANY_INVITATIONS", "Too many invitations were sent. Try again in an hour.");
  }

  /** What differs between a manager and an Admin who adds someone. */
  private record Steps(
      Consumer<AccountName> addManager,
      Consumer<String> saveInvitation,
      Consumer<String> sendNotice) {}

  /** One invitation counts twice: for who sends it and for who gets it. */
  private record Counted(CountedEmail byInviter, CountedEmail toReceiver) {}
}
