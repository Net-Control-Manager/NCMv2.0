package com.ncm.app.controller;

import com.ncm.app.dto.station.ChangeStationNamesRequest;
import com.ncm.app.dto.station.EnterPreviousCallsignRequest;
import com.ncm.app.dto.station.ListedStationResponse;
import com.ncm.app.dto.station.ResetStationLocationRequest;
import com.ncm.app.dto.station.StationLocationResponse;
import com.ncm.app.dto.station.StationSearchRequest;
import com.ncm.app.dto.station.TypeStationLocationRequest;
import com.ncm.app.service.station.StationLocationService;
import com.ncm.app.service.station.StationManagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Stations, for Admins. A User's own ones are in {@link ClaimedStationController}. */
@RestController
@RequestMapping("/api/v1/admin/stations")
@RequiredArgsConstructor
class AdminStationController {

  private final StationManagementService stationManagementService;
  private final StationLocationService stationLocationService;

  /** A POST, because nginx logs the address of every request, and a search holds a name. */
  @PostMapping("/search")
  PagedModel<ListedStationResponse> searchStations(
      @Valid @RequestBody StationSearchRequest request, @ParameterObject Pageable pageable) {
    return new PagedModel<>(stationManagementService.searchStations(request, pageable));
  }

  @PutMapping("/{id}/names")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void changeStationNames(
      @PathVariable long id, @Valid @RequestBody ChangeStationNamesRequest request) {
    stationManagementService.changeNames(id, request);
  }

  @PutMapping("/{id}/previous-callsign")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void enterPreviousCallsign(
      @PathVariable long id, @Valid @RequestBody EnterPreviousCallsignRequest request) {
    stationManagementService.enterPreviousCallsign(id, request);
  }

  @GetMapping("/{id}/location")
  StationLocationResponse getStationLocation(@PathVariable long id) {
    return stationLocationService.getLocation(id);
  }

  @PutMapping("/{id}/location")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void typeStationLocation(
      @PathVariable long id, @Valid @RequestBody TypeStationLocationRequest request) {
    stationLocationService.typeLocation(id, request);
  }

  @PostMapping("/{id}/location/reset")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void resetStationLocation(
      @PathVariable long id, @Valid @RequestBody ResetStationLocationRequest request) {
    stationLocationService.resetLocation(id, request);
  }
}
