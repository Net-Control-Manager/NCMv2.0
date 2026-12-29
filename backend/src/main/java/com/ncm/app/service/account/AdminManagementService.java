package com.ncm.app.service.account;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.account.AdminResponse;
import com.ncm.app.dto.account.AdminSearchRequest;
import com.ncm.app.dto.account.ChangeAdminRequest;
import com.ncm.app.dto.account.ChangeEmailRequest;
import com.ncm.app.dto.account.ConfirmEmailChangeRequest;
import com.ncm.app.dto.account.InviteAdminRequest;
import com.ncm.app.service.SortRules;
import com.ncm.app.util.EmailAddresses;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

/** How Admins add, change and remove Admins (spec A2.2 AC6). Every change needs a recent code. */
@Service
@RequiredArgsConstructor
public class AdminManagementService {

  /** Not every column: the order of the password hashes, for example, is nobody's business. */
  private static final Map<String, String> SORT_COLUMNS =
      Map.of("email", "email", "firstName", "first_name", "lastName", "last_name");

  private final AdminAccountService adminAccountService;
  private final AccountEmailService accountEmailService;
  private final AccountSessions accountSessions;

  @PreAuthorize("@accessRules.admin()")
  public Page<AdminResponse> searchAdmins(AdminSearchRequest request, Pageable pageable) {
    return adminAccountService.searchAdmins(
        request, SortRules.sortedPageOfColumns(pageable, SORT_COLUMNS, "id"));
  }

  /** For the Admin's own account page (spec A2.7 AC1). */
  @PreAuthorize("@accessRules.admin()")
  public AdminResponse getOwnAdmin() {
    return adminAccountService.getAdmin(AccountSessions.requireCurrentAccount());
  }

  /** Can be repeated until the invited Admin has completed the setup: only the last link works. */
  @PreAuthorize("@accessRules.adminWithRecentCode()")
  public void inviteAdmin(InviteAdminRequest request) {
    AccountName invited = adminAccountService.addInvitedAdmin(request.email());
    accountEmailService.sendAdminInvitation(invited, request.email());
  }

  @PreAuthorize("@accessRules.adminWithRecentCode()")
  public AdminResponse changeAdmin(UUID id, ChangeAdminRequest request) {
    return adminAccountService.changeDetails(admin(id), request);
  }

  /** Tells the old address first: without that email there is no link. */
  @PreAuthorize("@accessRules.adminWithRecentCode()")
  public void requestEmailChange(UUID id, ChangeEmailRequest request) {
    String newEmail = EmailAddresses.normalize(request.newEmail());
    adminAccountService.requireEmailChangeAllowed(admin(id), newEmail);
    accountEmailService.sendAdminEmailChangeNotice(adminAccountService.getEmail(admin(id)));
    SecretValue link = adminAccountService.createEmailChangeLink(admin(id), newEmail);
    accountEmailService.sendEmailChangeLink(newEmail, link);
  }

  /**
   * Only for the Admin whose address changes, fully logged in. Otherwise a stranger who gets the
   * link because of a typing mistake could confirm it, and then reset the password.
   */
  @PreAuthorize("@accessRules.admin()")
  public void confirmEmailChange(ConfirmEmailChangeRequest request) {
    adminAccountService.changeEmailFromLink(
        AccountSessions.requireCurrentAccount(), request.token());
  }

  @PreAuthorize("@accessRules.adminWithRecentCode()")
  public void removeAdmin(UUID id) {
    adminAccountService.removeAdmin(admin(id));
    accountSessions.endAll(admin(id));
  }

  private static AccountName admin(UUID id) {
    return new AccountName(AccountKind.ADMIN, id);
  }
}
