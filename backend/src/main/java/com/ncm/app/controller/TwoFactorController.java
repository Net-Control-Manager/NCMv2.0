package com.ncm.app.controller;

import com.ncm.app.dto.login.RecoveryCodesResponse;
import com.ncm.app.dto.login.TotpSetupResponse;
import com.ncm.app.dto.login.TwoFactorCodeRequest;
import com.ncm.app.service.account.UserTwoFactorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Turns 2FA on and off for the logged-in User. */
@RestController
@RequestMapping("/api/v1/account/two-factor")
@RequiredArgsConstructor
class TwoFactorController {

  private final UserTwoFactorService userTwoFactorService;

  @PostMapping("/totp")
  TotpSetupResponse startUserTotp() {
    return userTwoFactorService.startTotp();
  }

  @PostMapping("/totp/confirm")
  RecoveryCodesResponse turnOnTotp(@Valid @RequestBody TwoFactorCodeRequest request) {
    return userTwoFactorService.turnOnTotp(request);
  }

  @DeleteMapping("/totp")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void turnOffTotp() {
    userTwoFactorService.turnOffTotp();
  }

  @PostMapping("/email-codes")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void startEmailCodes() {
    userTwoFactorService.startEmailCodes();
  }

  @PostMapping("/email-codes/confirm")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void turnOnEmailCodes(@Valid @RequestBody TwoFactorCodeRequest request) {
    userTwoFactorService.turnOnEmailCodes(request);
  }

  @DeleteMapping("/email-codes")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void turnOffEmailCodes() {
    userTwoFactorService.turnOffEmailCodes();
  }
}
