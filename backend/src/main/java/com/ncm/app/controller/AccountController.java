package com.ncm.app.controller;

import com.ncm.app.dto.account.AccountResponse;
import com.ncm.app.dto.account.ChangePasswordRequest;
import com.ncm.app.dto.account.ChangePhoneNumberRequest;
import com.ncm.app.dto.account.ChangePreferencesRequest;
import com.ncm.app.service.account.OwnAccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The logged-in User's own account. */
@RestController
@RequestMapping("/api/v1/account")
@RequiredArgsConstructor
class AccountController {

  private final OwnAccountService ownAccountService;

  @GetMapping
  AccountResponse getAccount() {
    return ownAccountService.getAccount();
  }

  @PutMapping("/phone-number")
  AccountResponse changePhoneNumber(@Valid @RequestBody ChangePhoneNumberRequest request) {
    return ownAccountService.changePhoneNumber(request);
  }

  @PutMapping("/preferences")
  AccountResponse changePreferences(@Valid @RequestBody ChangePreferencesRequest request) {
    return ownAccountService.changePreferences(request);
  }

  @PutMapping("/password")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void changePassword(@Valid @RequestBody ChangePasswordRequest request) {
    ownAccountService.changePassword(request);
  }

  @DeleteMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void deleteAccount() {
    ownAccountService.deleteAccount();
  }
}
