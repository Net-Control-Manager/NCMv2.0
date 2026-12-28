package com.ncm.app.controller;

import com.ncm.app.dto.account.UserResponse;
import com.ncm.app.dto.account.UserSearchRequest;
import com.ncm.app.service.account.UserManagementService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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
}
