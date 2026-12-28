package com.ncm.app.controller;

import com.ncm.app.dto.account.AcceptAdminInvitationRequest;
import com.ncm.app.service.account.AdminInvitationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Open to everyone, so not under /api/v1/admin/, where everything needs a code from the
 * authenticator app. nginx limits how often one internet address may call this path.
 */
@RestController
@RequestMapping("/api/v1/admin-invitation")
@RequiredArgsConstructor
class AdminInvitationController {

  private final AdminInvitationService adminInvitationService;

  @PostMapping("/accept")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void acceptAdminInvitation(@Valid @RequestBody AcceptAdminInvitationRequest request) {
    adminInvitationService.acceptInvitation(request);
  }
}
