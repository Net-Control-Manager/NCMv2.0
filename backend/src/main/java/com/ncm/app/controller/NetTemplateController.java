package com.ncm.app.controller;

import com.ncm.app.dto.net.NetTemplateRequest;
import com.ncm.app.dto.net.NetTemplateResponse;
import com.ncm.app.service.net.NetTemplateService;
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

/** The Net Templates of a Group (spec A3.4). */
@RestController
@RequestMapping("/api/v1/groups/{groupId}/net-templates")
@RequiredArgsConstructor
class NetTemplateController {

  private final NetTemplateService netTemplateService;

  @GetMapping
  List<NetTemplateResponse> getNetTemplates(@PathVariable UUID groupId) {
    return netTemplateService.findNetTemplates(groupId);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  ResponseEntity<NetTemplateResponse> createNetTemplate(
      @PathVariable UUID groupId, @Valid @RequestBody NetTemplateRequest request) {
    NetTemplateResponse created = netTemplateService.createNetTemplate(groupId, request);
    return ResponseEntity.created(
            URI.create("/api/v1/groups/" + groupId + "/net-templates/" + created.id()))
        .body(created);
  }

  @PutMapping("/{netTemplateId}")
  NetTemplateResponse changeNetTemplate(
      @PathVariable UUID groupId,
      @PathVariable UUID netTemplateId,
      @RequestParam long version,
      @Valid @RequestBody NetTemplateRequest request) {
    return netTemplateService.changeNetTemplate(groupId, netTemplateId, version, request);
  }

  @DeleteMapping("/{netTemplateId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void deleteNetTemplate(
      @PathVariable UUID groupId, @PathVariable UUID netTemplateId, @RequestParam long version) {
    netTemplateService.deleteNetTemplate(groupId, netTemplateId, version);
  }
}
