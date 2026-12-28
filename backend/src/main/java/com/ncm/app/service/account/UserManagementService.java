package com.ncm.app.service.account;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.account.UserResponse;
import com.ncm.app.dto.account.UserSearchRequest;
import com.ncm.app.exception.BusinessRuleException;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

/** What Admins do with User accounts (spec A2.2 AC7). Every change needs a recent code. */
@Service
@RequiredArgsConstructor
public class UserManagementService {

  static final String SORT_UNKNOWN = "SORT_UNKNOWN";

  private static final String EMAIL = "email";

  /** Not every field: the order of the password hashes, for example, is nobody's business. */
  private static final Set<String> SORT_FIELDS = Set.of(EMAIL, "isSuspended", "isDeleted");

  private final UserAccountService userAccountService;
  private final AccountSessions accountSessions;

  @PreAuthorize("@accessRules.admin()")
  public Page<UserResponse> searchUsers(UserSearchRequest request, Pageable pageable) {
    if (!pageable.getSort().stream().map(Sort.Order::getProperty).allMatch(SORT_FIELDS::contains)) {
      throw new BusinessRuleException(SORT_UNKNOWN, "Users can't be sorted by that field.");
    }
    // The address is different for each User, so no User is on two pages or on none.
    Sort sort = pageable.getSort().and(Sort.by(EMAIL));
    return userAccountService.searchUsers(
        request.email(), PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort));
  }

  @PreAuthorize("@accessRules.adminWithRecentCode()")
  public UserResponse suspendUser(UUID id) {
    UserResponse suspended = userAccountService.suspendUser(user(id));
    accountSessions.endAll(user(id));
    return suspended;
  }

  @PreAuthorize("@accessRules.adminWithRecentCode()")
  public UserResponse unsuspendUser(UUID id) {
    return userAccountService.unsuspendUser(user(id));
  }

  /** Of a deleted account. A User who was also suspended stays suspended. */
  @PreAuthorize("@accessRules.adminWithRecentCode()")
  public UserResponse restoreUser(UUID id) {
    return userAccountService.restoreUser(user(id));
  }

  private static AccountName user(UUID id) {
    return new AccountName(AccountKind.USER, id);
  }
}
