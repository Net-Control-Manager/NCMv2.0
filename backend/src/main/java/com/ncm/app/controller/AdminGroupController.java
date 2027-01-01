package com.ncm.app.controller;

import com.ncm.app.dto.group.ChangeGroupNamesRequest;
import com.ncm.app.dto.group.GroupResponse;
import com.ncm.app.dto.group.GroupSearchRequest;
import com.ncm.app.dto.group.ListedGroupResponse;
import com.ncm.app.service.group.GroupManagementService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** All Groups, for Admins. Those that a User manages are in {@link GroupController}. */
@RestController
@RequestMapping("/api/v1/admin/groups")
@RequiredArgsConstructor
class AdminGroupController {

  private final GroupManagementService groupManagementService;

  /** A POST, because nginx logs the address of every request, and a search may hold an email. */
  @PostMapping("/search")
  PagedModel<ListedGroupResponse> searchGroups(
      @Valid @RequestBody GroupSearchRequest request, @ParameterObject Pageable pageable) {
    return new PagedModel<>(groupManagementService.searchGroups(request, pageable));
  }

  /** To choose from in the filter of the search. */
  @GetMapping("/used-group-types")
  List<String> getUsedGroupTypes() {
    return groupManagementService.findUsedGroupTypes();
  }

  /** Also a deleted one. */
  @GetMapping("/{groupId}")
  GroupResponse getGroupAsAdmin(@PathVariable UUID groupId) {
    return groupManagementService.getGroup(groupId);
  }

  /** Only what an Admin may change. Nothing else of the information can be sent (AC3). */
  @PutMapping("/{groupId}/names")
  GroupResponse changeGroupNames(
      @PathVariable UUID groupId, @Valid @RequestBody ChangeGroupNamesRequest request) {
    return groupManagementService.changeNames(groupId, request);
  }

  @PostMapping("/{groupId}/restore")
  GroupResponse restoreGroup(@PathVariable UUID groupId) {
    return groupManagementService.restoreGroup(groupId);
  }
}
