package com.ncm.app.service.adminaction;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dao.AdminActionRepository;
import com.ncm.app.model.AdminAction;
import com.ncm.app.model.AdminActionKind;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * The record of who did what as an Admin (spec A2.2 AC26). Works only inside the transaction that
 * makes the change, so neither is saved without the other. Changes to External Service Keys have
 * their own record, because they are in another database.
 */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class AdminActionService {

  private final AdminActionRepository adminActionRepository;

  /** Records an action by the logged-in Admin. */
  public void recordAction(AdminActionKind kind, String subjectId) {
    recordAction(kind, subjectId, null);
  }

  /**
   * Records an action by the logged-in Admin.
   *
   * @param detail what the kind and the subject don't say. Only IDs and fixed texts
   */
  public void recordAction(AdminActionKind kind, String subjectId, String detail) {
    AccountName admin =
        AccountSessions.currentAccount()
            .filter(account -> account.kind() == AccountKind.ADMIN)
            .orElseThrow(() -> new IllegalStateException("No Admin is logged in: " + kind));
    add(kind, admin.id(), subjectId, detail);
  }

  /**
   * Records what Admins do to their own account, or to nobody's. For their own account, also with
   * an emailed link. Then nobody has to be logged in, and whoever is logged in in that browser has
   * nothing to do with it.
   */
  public void recordOwnAction(AdminActionKind kind, AccountName admin) {
    add(kind, admin.id(), admin.id().toString(), null);
  }

  /** The only action without an Admin: NCM does it when it starts (AC1). */
  public void recordFirstAdmin(UUID firstAdminId) {
    add(AdminActionKind.FIRST_ADMIN_CREATED, null, firstAdminId.toString(), null);
  }

  private void add(AdminActionKind kind, UUID adminId, String subjectId, String detail) {
    adminActionRepository.add(new AdminAction(kind, adminId, subjectId, detail, Instant.now()));
  }
}
