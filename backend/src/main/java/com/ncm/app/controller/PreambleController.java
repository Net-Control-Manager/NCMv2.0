package com.ncm.app.controller;

import com.ncm.app.dto.group.GroupTextRequest;
import com.ncm.app.dto.group.GroupTextResponse;
import com.ncm.app.dto.group.SeenGroupText;
import com.ncm.app.service.group.GroupTextKind;
import com.ncm.app.service.group.GroupTextService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The Preambles of a Group (spec A3.5). */
@RestController
@RequestMapping("/api/v1/groups/{groupId}/preambles")
@RequiredArgsConstructor
class PreambleController {

  private static final GroupTextKind KIND = GroupTextKind.PREAMBLE;

  private final GroupTextService groupTextService;

  @GetMapping
  List<GroupTextResponse> getPreambles(@PathVariable UUID groupId) {
    return groupTextService.findTexts(KIND, groupId);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  ResponseEntity<GroupTextResponse> createPreamble(
      @PathVariable UUID groupId, @Valid @RequestBody GroupTextRequest request) {
    GroupTextResponse created = groupTextService.createText(KIND, groupId, request);
    return ResponseEntity.created(
            URI.create("/api/v1/groups/" + groupId + "/preambles/" + created.id()))
        .body(created);
  }

  @PutMapping("/{textId}")
  GroupTextResponse changePreamble(
      @PathVariable UUID groupId,
      @PathVariable UUID textId,
      @RequestParam long version,
      @Valid @RequestBody GroupTextRequest request) {
    return groupTextService.changeText(KIND, groupId, new SeenGroupText(textId, version), request);
  }

  @DeleteMapping("/{textId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void deletePreamble(
      @PathVariable UUID groupId, @PathVariable UUID textId, @RequestParam long version) {
    groupTextService.deleteText(KIND, groupId, new SeenGroupText(textId, version));
  }
}
