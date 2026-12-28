package com.ncm.app.controller;

import com.ncm.app.dto.ExternalServiceKeyName;
import com.ncm.app.dto.ExternalServiceKeyStatusResponse;
import com.ncm.app.dto.UpdateExternalServiceKeyRequest;
import com.ncm.app.service.externalservicekey.ExternalServiceKeyService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/external-service-keys")
@RequiredArgsConstructor
class ExternalServiceKeyController {

  private final ExternalServiceKeyService externalServiceKeyService;

  @GetMapping
  List<ExternalServiceKeyStatusResponse> listKeyStatuses() {
    return externalServiceKeyService.listKeyStatuses();
  }

  @PutMapping("/{name}")
  ExternalServiceKeyStatusResponse updateKey(
      @PathVariable ExternalServiceKeyName name,
      @Valid @RequestBody UpdateExternalServiceKeyRequest request) {
    return externalServiceKeyService.updateKey(name, request.value());
  }
}
