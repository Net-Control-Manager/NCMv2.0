package com.ncm.app.controller;

import com.ncm.app.dto.account.AdminResponse;
import com.ncm.app.dto.account.AdminSearchRequest;
import com.ncm.app.dto.account.ChangeAdminRequest;
import com.ncm.app.dto.account.ChangeEmailRequest;
import com.ncm.app.dto.account.ConfirmEmailChangeRequest;
import com.ncm.app.dto.account.InviteAdminRequest;
import com.ncm.app.service.account.AdminManagementService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/admins")
@RequiredArgsConstructor
class AdminController {

  private final AdminManagementService adminManagementService;

  /** A POST, because nginx logs the address of every request, and a search holds an email. */
  @PostMapping("/search")
  PagedModel<AdminResponse> searchAdmins(
      @Valid @RequestBody AdminSearchRequest request, @ParameterObject Pageable pageable) {
    return new PagedModel<>(adminManagementService.searchAdmins(request, pageable));
  }

  @GetMapping("/own")
  AdminResponse getOwnAdmin() {
    return adminManagementService.getOwnAdmin();
  }

  @PostMapping("/invitations")
  @ResponseStatus(HttpStatus.ACCEPTED)
  void inviteAdmin(@Valid @RequestBody InviteAdminRequest request) {
    adminManagementService.inviteAdmin(request);
  }

  @PutMapping("/{id}")
  AdminResponse changeAdmin(@PathVariable UUID id, @Valid @RequestBody ChangeAdminRequest request) {
    return adminManagementService.changeAdmin(id, request);
  }

  @PostMapping("/{id}/email-change")
  @ResponseStatus(HttpStatus.ACCEPTED)
  void requestAdminEmailChange(
      @PathVariable UUID id, @Valid @RequestBody ChangeEmailRequest request) {
    adminManagementService.requestEmailChange(id, request);
  }

  @PostMapping("/email-change/confirm")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void confirmAdminEmailChange(@Valid @RequestBody ConfirmEmailChangeRequest request) {
    adminManagementService.confirmEmailChange(request);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void removeAdmin(@PathVariable UUID id) {
    adminManagementService.removeAdmin(id);
  }
}
