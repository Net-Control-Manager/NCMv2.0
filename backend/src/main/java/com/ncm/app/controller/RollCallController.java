package com.ncm.app.controller;

import com.ncm.app.dto.net.RollCallRequest;
import com.ncm.app.dto.net.RollCallResponse;
import com.ncm.app.service.net.RollCallService;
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

/** The Roll Calls of a Group (spec A3.4). */
@RestController
@RequestMapping("/api/v1/groups/{groupId}/roll-calls")
@RequiredArgsConstructor
class RollCallController {

  private final RollCallService rollCallService;

  @GetMapping
  List<RollCallResponse> getRollCalls(@PathVariable UUID groupId) {
    return rollCallService.findRollCalls(groupId);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  ResponseEntity<RollCallResponse> createRollCall(
      @PathVariable UUID groupId, @Valid @RequestBody RollCallRequest request) {
    RollCallResponse created = rollCallService.createRollCall(groupId, request);
    return ResponseEntity.created(
            URI.create("/api/v1/groups/" + groupId + "/roll-calls/" + created.id()))
        .body(created);
  }

  @PutMapping("/{rollCallId}")
  RollCallResponse changeRollCall(
      @PathVariable UUID groupId,
      @PathVariable UUID rollCallId,
      @RequestParam long version,
      @Valid @RequestBody RollCallRequest request) {
    return rollCallService.changeRollCall(groupId, rollCallId, version, request);
  }

  @DeleteMapping("/{rollCallId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void deleteRollCall(
      @PathVariable UUID groupId, @PathVariable UUID rollCallId, @RequestParam long version) {
    rollCallService.deleteRollCall(groupId, rollCallId, version);
  }
}
