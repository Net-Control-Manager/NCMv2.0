package com.ncm.app.controller;

import com.ncm.app.dto.account.ChangeEmailRequest;
import com.ncm.app.dto.account.ConfirmEmailChangeRequest;
import com.ncm.app.service.account.EmailChangeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Changes the logged-in User's email address in two steps. */
@RestController
@RequestMapping("/api/v1/account/email-change")
@RequiredArgsConstructor
class EmailChangeController {

  private final EmailChangeService emailChangeService;

  @PostMapping
  @ResponseStatus(HttpStatus.ACCEPTED)
  void requestEmailChange(@Valid @RequestBody ChangeEmailRequest request) {
    emailChangeService.requestChange(request);
  }

  @PostMapping("/confirm")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void confirmEmailChange(@Valid @RequestBody ConfirmEmailChangeRequest request) {
    emailChangeService.confirmChange(request);
  }
}
