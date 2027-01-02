package com.ncm.app.controller;

import com.ncm.app.dto.group.ChangeGroupFrequencyRequest;
import com.ncm.app.dto.group.GroupFrequencyRequest;
import com.ncm.app.dto.group.GroupFrequencyResponse;
import com.ncm.app.dto.group.ReorderGroupFrequenciesRequest;
import com.ncm.app.service.group.GroupFrequencyManagementService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Works like {@link GroupFrequencyController}, for Admins and any Group (spec A3.7 AC2). */
@RestController
@RequestMapping("/api/v1/admin/groups/{groupId}/frequencies")
@RequiredArgsConstructor
class AdminGroupFrequencyController {

  private final GroupFrequencyManagementService groupFrequencyManagementService;

  /** Puts it at the end. */
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  ResponseEntity<GroupFrequencyResponse> addGroupFrequencyAsAdmin(
      @PathVariable UUID groupId, @Valid @RequestBody GroupFrequencyRequest request) {
    GroupFrequencyResponse added = groupFrequencyManagementService.addFrequency(groupId, request);
    return ResponseEntity.created(
            URI.create("/api/v1/admin/groups/" + groupId + "/frequencies/" + added.id()))
        .body(added);
  }

  @PutMapping("/{frequencyId}")
  GroupFrequencyResponse changeGroupFrequencyAsAdmin(
      @PathVariable UUID groupId,
      @PathVariable UUID frequencyId,
      @Valid @RequestBody ChangeGroupFrequencyRequest request) {
    return groupFrequencyManagementService.changeFrequency(groupId, frequencyId, request);
  }

  /** Returns all of them, because the ones that moved have a new version. */
  @PutMapping("/order")
  List<GroupFrequencyResponse> reorderGroupFrequenciesAsAdmin(
      @PathVariable UUID groupId, @Valid @RequestBody ReorderGroupFrequenciesRequest request) {
    return groupFrequencyManagementService.reorderFrequencies(groupId, request);
  }

  @DeleteMapping("/{frequencyId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void removeGroupFrequencyAsAdmin(
      @PathVariable UUID groupId, @PathVariable UUID frequencyId, @RequestParam long version) {
    groupFrequencyManagementService.removeFrequency(groupId, frequencyId, version);
  }
}
