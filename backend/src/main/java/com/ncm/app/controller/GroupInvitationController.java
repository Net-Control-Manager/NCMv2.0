package com.ncm.app.controller;

import com.ncm.app.dto.group.GroupInvitationResponse;
import com.ncm.app.dto.group.InviteManagerRequest;
import com.ncm.app.service.group.GroupInvitationService;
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

/** Further managers of a Group, and the logged-in User's own invitations (spec A3.2). */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class GroupInvitationController {

  private final GroupInvitationService groupInvitationService;

  /** By callsign they are a manager at once, by email address they get an invitation. */
  @PostMapping("/groups/{groupId}/manager-invitations")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void inviteGroupManager(
      @PathVariable UUID groupId, @Valid @RequestBody InviteManagerRequest request) {
    groupInvitationService.inviteManager(groupId, request);
  }

  @GetMapping("/account/group-invitations")
  List<GroupInvitationResponse> getGroupInvitations() {
    return groupInvitationService.findInvitations();
  }

  @PostMapping("/account/group-invitations/{id}/accept")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void acceptGroupInvitation(@PathVariable UUID id) {
    groupInvitationService.acceptInvitation(id);
  }

  @DeleteMapping("/account/group-invitations/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void declineGroupInvitation(@PathVariable UUID id) {
    groupInvitationService.declineInvitation(id);
  }
}
