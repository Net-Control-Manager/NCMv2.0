package com.ncm.app.controller;

import com.ncm.app.service.account.UserTwoFactorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Spring Security's filters answer the other login requests. */
@RestController
@RequestMapping("/api/v1/login/email-code")
@RequiredArgsConstructor
class LoginCodeController {

  private final UserTwoFactorService userTwoFactorService;

  @PostMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void sendLoginCode() {
    userTwoFactorService.sendLoginCode();
  }
}
