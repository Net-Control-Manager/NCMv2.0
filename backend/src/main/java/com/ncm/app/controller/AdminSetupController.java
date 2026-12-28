package com.ncm.app.controller;

import com.ncm.app.dto.account.AdminSetupResponse;
import com.ncm.app.dto.account.CompleteAdminSetupRequest;
import com.ncm.app.dto.login.RecoveryCodesResponse;
import com.ncm.app.service.account.AdminSetupService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Not under /api/v1/admin/, because everything there needs a code from the authenticator app. */
@RestController
@RequestMapping("/api/v1/admin-setup")
@RequiredArgsConstructor
class AdminSetupController {

  private final AdminSetupService adminSetupService;

  @PostMapping("/totp")
  AdminSetupResponse startTotp() {
    return adminSetupService.startTotp();
  }

  @PostMapping("/complete")
  RecoveryCodesResponse completeSetup(@Valid @RequestBody CompleteAdminSetupRequest request) {
    return adminSetupService.completeSetup(request);
  }
}
