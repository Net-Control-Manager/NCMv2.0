package com.ncm.app.controller;

import com.ncm.app.dto.station.ChangeStationDetailsRequest;
import com.ncm.app.dto.station.ChooseStationRequest;
import com.ncm.app.dto.station.ClaimStationRequest;
import com.ncm.app.dto.station.ClaimedStationResponse;
import com.ncm.app.dto.station.StationDetailsResponse;
import com.ncm.app.service.station.StationClaimService;
import com.ncm.app.service.station.StationDetailsService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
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

/** The logged-in User's own Stations (specs A2.5 and A2.6). */
@RestController
@RequestMapping("/api/v1/account")
@RequiredArgsConstructor
class ClaimedStationController {

  private final StationClaimService stationClaimService;
  private final StationDetailsService stationDetailsService;

  @GetMapping("/stations")
  List<ClaimedStationResponse> getStations() {
    return stationClaimService.findStations();
  }

  @PostMapping("/stations")
  @ResponseStatus(HttpStatus.CREATED)
  ResponseEntity<ClaimedStationResponse> claimStation(
      @Valid @RequestBody ClaimStationRequest request) {
    ClaimedStationResponse claimed = stationClaimService.claimStation(request);
    return ResponseEntity.created(URI.create("/api/v1/account/stations/" + claimed.id()))
        .body(claimed);
  }

  @GetMapping("/stations/{id}")
  StationDetailsResponse getStationDetails(@PathVariable long id) {
    return stationDetailsService.getDetails(id);
  }

  @PutMapping("/stations/{id}")
  StationDetailsResponse changeStationDetails(
      @PathVariable long id, @Valid @RequestBody ChangeStationDetailsRequest request) {
    return stationDetailsService.changeDetails(id, request);
  }

  @DeleteMapping("/stations/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void releaseStation(@PathVariable long id) {
    stationClaimService.releaseStation(id);
  }

  /** Which of two Stations the User acts as. The session answer has its callsign. */
  @PutMapping("/current-station")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void chooseStation(@Valid @RequestBody ChooseStationRequest request) {
    stationClaimService.chooseStation(request.stationId());
  }
}
