package com.ncm.app.controller;

import com.ncm.app.dto.group.ChangeGroupFrequencyRequest;
import com.ncm.app.dto.group.GroupFrequencyRequest;
import com.ncm.app.dto.group.GroupFrequencyResponse;
import com.ncm.app.dto.group.ReorderGroupFrequenciesRequest;
import com.ncm.app.service.group.GroupFrequencyService;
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

/**
 * The frequencies of a Group, one at a time (spec A3.3 AC3). Reading the Group returns them all.
 */
@RestController
@RequestMapping("/api/v1/groups/{groupId}/frequencies")
@RequiredArgsConstructor
class GroupFrequencyController {

  private final GroupFrequencyService groupFrequencyService;

  /** Puts it at the end. */
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  ResponseEntity<GroupFrequencyResponse> addGroupFrequency(
      @PathVariable UUID groupId, @Valid @RequestBody GroupFrequencyRequest request) {
    GroupFrequencyResponse added = groupFrequencyService.addFrequency(groupId, request);
    return ResponseEntity.created(
            URI.create("/api/v1/groups/" + groupId + "/frequencies/" + added.id()))
        .body(added);
  }

  @PutMapping("/{frequencyId}")
  GroupFrequencyResponse changeGroupFrequency(
      @PathVariable UUID groupId,
      @PathVariable UUID frequencyId,
      @Valid @RequestBody ChangeGroupFrequencyRequest request) {
    return groupFrequencyService.changeFrequency(groupId, frequencyId, request);
  }

  /** Returns all of them, because the ones that moved have a new version. */
  @PutMapping("/order")
  List<GroupFrequencyResponse> reorderGroupFrequencies(
      @PathVariable UUID groupId, @Valid @RequestBody ReorderGroupFrequenciesRequest request) {
    return groupFrequencyService.reorderFrequencies(groupId, request);
  }

  @DeleteMapping("/{frequencyId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void removeGroupFrequency(
      @PathVariable UUID groupId, @PathVariable UUID frequencyId, @RequestParam long version) {
    groupFrequencyService.removeFrequency(groupId, frequencyId, version);
  }
}
