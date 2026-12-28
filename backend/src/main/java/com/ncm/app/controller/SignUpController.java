package com.ncm.app.controller;

import com.ncm.app.dto.account.CompleteSignUpRequest;
import com.ncm.app.dto.account.SignUpRequest;
import com.ncm.app.service.account.SignUpService;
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
@RequestMapping("/api/v1/sign-up")
@RequiredArgsConstructor
class SignUpController {

  private final SignUpService signUpService;

  @PostMapping("/link")
  @ResponseStatus(HttpStatus.ACCEPTED)
  void requestSignUpLink(@Valid @RequestBody SignUpRequest request) {
    signUpService.requestLink(request);
  }

  @PostMapping("/complete")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void completeSignUp(@Valid @RequestBody CompleteSignUpRequest request) {
    signUpService.completeSignUp(request);
  }
}
