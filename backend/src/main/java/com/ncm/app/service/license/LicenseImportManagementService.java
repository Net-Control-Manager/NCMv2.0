package com.ncm.app.service.license;

import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.exception.ConflictException;
import com.ncm.app.model.AdminActionKind;
import com.ncm.app.service.adminaction.AdminActionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What Admins do with the import of FCC licenses (spec A2.3 AC12). */
@Service
@RequiredArgsConstructor
public class LicenseImportManagementService {

  private final LicenseImportService licenseImportService;
  private final AdminActionService adminActionService;

  /**
   * Records the action first, so no import starts without a record. If one is running already
   * (AC13), the record is rolled back. The import itself has nothing to do with this transaction.
   */
  @PreAuthorize("@accessRules.admin()")
  @Transactional
  public void startImport() {
    adminActionService.recordOwnAction(
        AdminActionKind.FCC_LICENSE_IMPORT_STARTED, AccountSessions.requireCurrentAccount());
    if (!licenseImportService.startImport()) {
      throw new ConflictException("IMPORT_RUNNING", "An import of licenses is already running.");
    }
  }
}
