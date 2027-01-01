package com.ncm.app.controller;

import com.ncm.app.dto.group.ChangeGroupInformationRequest;
import com.ncm.app.dto.group.CreateGroupRequest;
import com.ncm.app.dto.group.GroupResponse;
import com.ncm.app.dto.group.GroupSummaryResponse;
import com.ncm.app.service.group.GroupDeletionService;
import com.ncm.app.service.group.GroupService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The Groups that the logged-in User manages (spec A3.2, A3.3). */
@RestController
@RequestMapping("/api/v1/groups")
@RequiredArgsConstructor
class GroupController {

  private final GroupService groupService;
  private final GroupDeletionService groupDeletionService;

  @GetMapping
  List<GroupSummaryResponse> getGroups() {
    return groupService.findGroups();
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  ResponseEntity<GroupResponse> createGroup(@Valid @RequestBody CreateGroupRequest request) {
    GroupResponse created = groupService.createGroup(request);
    return ResponseEntity.created(URI.create("/api/v1/groups/" + created.id())).body(created);
  }

  @GetMapping("/{groupId}")
  GroupResponse getGroup(@PathVariable UUID groupId) {
    return groupService.getGroup(groupId);
  }

  @PutMapping("/{groupId}")
  GroupResponse changeGroupInformation(
      @PathVariable UUID groupId, @Valid @RequestBody ChangeGroupInformationRequest request) {
    return groupService.changeInformation(groupId, request);
  }

  /** Needs a recent login. */
  @DeleteMapping("/{groupId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void deleteGroup(@PathVariable UUID groupId) {
    groupDeletionService.deleteGroup(groupId);
  }
}
