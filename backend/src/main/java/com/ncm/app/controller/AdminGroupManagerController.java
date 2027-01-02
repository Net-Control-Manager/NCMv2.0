package com.ncm.app.controller;

import com.ncm.app.dto.group.InviteManagerRequest;
import com.ncm.app.dto.group.ListedManagerResponse;
import com.ncm.app.dto.group.ManagerInvitationResponse;
import com.ncm.app.service.group.GroupInvitationService;
import com.ncm.app.service.group.ManagerManagementService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The managers of any Group and their open invitations, for Admins (spec A3.7 AC2). */
@RestController
@RequestMapping("/api/v1/admin/groups/{groupId}")
@RequiredArgsConstructor
class AdminGroupManagerController {

  private final ManagerManagementService managerManagementService;
  private final GroupInvitationService groupInvitationService;

  @GetMapping("/managers")
  List<ListedManagerResponse> getGroupManagersAsAdmin(@PathVariable UUID groupId) {
    return managerManagementService.findManagers(groupId);
  }

  @GetMapping("/manager-invitations")
  List<ManagerInvitationResponse> getManagerInvitationsAsAdmin(@PathVariable UUID groupId) {
    return managerManagementService.findInvitations(groupId);
  }

  @DeleteMapping("/managers/{managerId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void removeGroupManagerAsAdmin(@PathVariable UUID groupId, @PathVariable UUID managerId) {
    managerManagementService.removeManager(groupId, managerId);
  }

  /** By callsign they are a manager at once, by email address they get an invitation. */
  @PostMapping("/manager-invitations")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void inviteGroupManagerAsAdmin(
      @PathVariable UUID groupId, @Valid @RequestBody InviteManagerRequest request) {
    groupInvitationService.inviteManagerAsAdmin(groupId, request);
  }

  @DeleteMapping("/manager-invitations/{invitationId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void withdrawManagerInvitationAsAdmin(
      @PathVariable UUID groupId, @PathVariable UUID invitationId) {
    managerManagementService.withdrawInvitation(groupId, invitationId);
  }
}
