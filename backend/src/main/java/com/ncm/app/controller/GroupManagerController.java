package com.ncm.app.controller;

import com.ncm.app.dto.group.GroupManagerResponse;
import com.ncm.app.dto.group.ManagerInvitationResponse;
import com.ncm.app.service.group.GroupManagerService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The managers of a Group and its open invitations (spec A3.3 AC4, AC5). */
@RestController
@RequestMapping("/api/v1/groups/{groupId}")
@RequiredArgsConstructor
class GroupManagerController {

  private final GroupManagerService groupManagerService;

  @GetMapping("/managers")
  List<GroupManagerResponse> getGroupManagers(@PathVariable UUID groupId) {
    return groupManagerService.findManagers(groupId);
  }

  /** With their own ID, a User leaves the Group. */
  @DeleteMapping("/managers/{managerId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void removeGroupManager(@PathVariable UUID groupId, @PathVariable UUID managerId) {
    groupManagerService.removeManager(groupId, managerId);
  }

  @GetMapping("/manager-invitations")
  List<ManagerInvitationResponse> getManagerInvitations(@PathVariable UUID groupId) {
    return groupManagerService.findInvitations(groupId);
  }

  @DeleteMapping("/manager-invitations/{invitationId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void withdrawManagerInvitation(@PathVariable UUID groupId, @PathVariable UUID invitationId) {
    groupManagerService.withdrawInvitation(groupId, invitationId);
  }
}
