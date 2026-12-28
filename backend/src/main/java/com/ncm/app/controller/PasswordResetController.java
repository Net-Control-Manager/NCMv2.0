package com.ncm.app.controller;

import com.ncm.app.dto.account.CompletePasswordResetRequest;
import com.ncm.app.dto.account.PasswordResetLinkRequest;
import com.ncm.app.dto.account.PasswordResetResponse;
import com.ncm.app.service.account.PasswordResetService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Open to everyone. nginx limits how often one internet address may call these paths. */
@RestController
@RequestMapping("/api/v1/password-reset")
@RequiredArgsConstructor
class PasswordResetController {

  private final PasswordResetService passwordResetService;

  @PostMapping("/user-link")
  @ResponseStatus(HttpStatus.ACCEPTED)
  void requestUserResetLink(@Valid @RequestBody PasswordResetLinkRequest request) {
    passwordResetService.requestUserLink(request);
  }

  @PostMapping("/admin-link")
  @ResponseStatus(HttpStatus.ACCEPTED)
  void requestAdminResetLink(@Valid @RequestBody PasswordResetLinkRequest request) {
    passwordResetService.requestAdminLink(request);
  }

  @PostMapping("/complete")
  PasswordResetResponse completePasswordReset(
      @Valid @RequestBody CompletePasswordResetRequest request, HttpServletRequest httpRequest) {
    return passwordResetService.completeReset(request, httpRequest.getRemoteAddr());
  }
}
