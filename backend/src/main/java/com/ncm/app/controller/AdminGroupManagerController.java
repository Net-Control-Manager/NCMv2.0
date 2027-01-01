package com.ncm.app.controller;

import com.ncm.app.dto.group.ListedManagerResponse;
import com.ncm.app.dto.group.ManagerInvitationResponse;
import com.ncm.app.service.group.ManagerManagementService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The managers of any Group and their open invitations, for Admins (spec A3.7 AC2). */
@RestController
@RequestMapping("/api/v1/admin/groups/{groupId}")
@RequiredArgsConstructor
class AdminGroupManagerController {

  private final ManagerManagementService managerManagementService;

  @GetMapping("/managers")
  List<ListedManagerResponse> getGroupManagersAsAdmin(@PathVariable UUID groupId) {
    return managerManagementService.findManagers(groupId);
  }

  @GetMapping("/manager-invitations")
  List<ManagerInvitationResponse> getManagerInvitationsAsAdmin(@PathVariable UUID groupId) {
    return managerManagementService.findInvitations(groupId);
  }
}
