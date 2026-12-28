package com.ncm.app.controller;

import com.ncm.app.dto.station.StationTokenResponse;
import com.ncm.app.dto.station.StationTokenSearchRequest;
import com.ncm.app.service.station.StationTokenManagementService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Station tokens, for Admins. */
@RestController
@RequestMapping("/api/v1/admin/station-tokens")
@RequiredArgsConstructor
class StationTokenController {

  private final StationTokenManagementService stationTokenManagementService;

  /** A POST, because nginx logs the address of every request, and a callsign names a person. */
  @PostMapping("/search")
  PagedModel<StationTokenResponse> searchStationTokens(
      @Valid @RequestBody StationTokenSearchRequest request, @ParameterObject Pageable pageable) {
    return new PagedModel<>(stationTokenManagementService.searchTokens(request, pageable));
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void revokeStationToken(@PathVariable UUID id) {
    stationTokenManagementService.revokeToken(id);
  }
}
