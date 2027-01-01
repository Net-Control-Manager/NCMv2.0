package com.ncm.app.controller;

import com.ncm.app.dto.account.ChangeEmailRequest;
import com.ncm.app.dto.account.RemoveAuthenticatorAppRequest;
import com.ncm.app.dto.account.UserResponse;
import com.ncm.app.dto.account.UserSearchRequest;
import com.ncm.app.service.account.UserManagementService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** User accounts, for Admins. A User's own account is in {@link AccountController}. */
@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
class UserController {

  private final UserManagementService userManagementService;

  /** A POST, because nginx logs the address of every request, and a search holds an email. */
  @PostMapping("/search")
  PagedModel<UserResponse> searchUsers(
      @Valid @RequestBody UserSearchRequest request, @ParameterObject Pageable pageable) {
    return new PagedModel<>(userManagementService.searchUsers(request, pageable));
  }

  @PostMapping("/{id}/suspend")
  UserResponse suspendUser(@PathVariable UUID id) {
    return userManagementService.suspendUser(id);
  }

  @PostMapping("/{id}/unsuspend")
  UserResponse unsuspendUser(@PathVariable UUID id) {
    return userManagementService.unsuspendUser(id);
  }

  @PostMapping("/{id}/restore")
  UserResponse restoreUser(@PathVariable UUID id) {
    return userManagementService.restoreUser(id);
  }

  @PostMapping("/{id}/password-reset-link")
  @ResponseStatus(HttpStatus.ACCEPTED)
  void sendUserPasswordResetLink(@PathVariable UUID id) {
    userManagementService.sendPasswordResetLink(id);
  }

  @PostMapping("/{id}/email-change")
  @ResponseStatus(HttpStatus.ACCEPTED)
  void requestUserEmailChange(
      @PathVariable UUID id, @Valid @RequestBody ChangeEmailRequest request) {
    userManagementService.requestEmailChange(id, request);
  }

  /** The request only confirms that the Admin checked who the User is. */
  @PostMapping("/{id}/authenticator-app/remove")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void removeUserAuthenticatorApp(
      @PathVariable UUID id, @Valid @RequestBody RemoveAuthenticatorAppRequest request) {
    userManagementService.removeAuthenticatorApp(id);
  }

  @DeleteMapping("/{id}/stations/{stationId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void releaseUserStation(@PathVariable UUID id, @PathVariable long stationId) {
    userManagementService.releaseStation(id, stationId);
  }
}
