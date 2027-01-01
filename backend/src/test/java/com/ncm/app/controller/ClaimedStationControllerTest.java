package com.ncm.app.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.app.dto.station.ClaimStationRequest;
import com.ncm.app.dto.station.ClaimedStationResponse;
import com.ncm.app.dto.station.StationKind;
import com.ncm.app.service.station.StationClaimService;
import com.ncm.app.service.station.StationDetailsService;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ClaimedStationController.class)
// A slice test has no security setup of its own; StationClaimServiceIntegrationTest has the real
// one.
@AutoConfigureMockMvc(addFilters = false)
class ClaimedStationControllerTest {

  private static final String STATIONS = "/api/v1/account/stations";
  private static final ClaimedStationResponse STATION =
      new ClaimedStationResponse(5, "W1TST", StationKind.HAM, false);

  private final MockMvc mockMvc;
  @MockitoBean private StationClaimService stationClaimService;
  @MockitoBean private StationDetailsService stationDetailsService;

  @Autowired
  ClaimedStationControllerTest(MockMvc mockMvc) {
    this.mockMvc = mockMvc;
  }

  @Test
  void AC8_showsTheStations() throws Exception {
    when(stationClaimService.findStations()).thenReturn(List.of(STATION));

    mockMvc
        .perform(get(STATIONS))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").value(5))
        .andExpect(jsonPath("$[0].kind").value("HAM"))
        .andExpect(jsonPath("$[0].isDeactivated").value(false));
  }

  @Test
  void AC1_claimsTheStationOfTheBody() throws Exception {
    when(stationClaimService.claimStation(new ClaimStationRequest("W1TST", "1 Main St")))
        .thenReturn(STATION);

    mockMvc
        .perform(
            post(STATIONS)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"callsign\": \"W1TST\", \"address\": \"1 Main St\"}"))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", STATIONS + "/5"))
        .andExpect(jsonPath("$.callsign").value("W1TST"));
  }

  @ParameterizedTest
  @CsvSource({"callsign, address", "address, callsign"})
  void aMissingFieldIsRefused(String given, String missing) throws Exception {
    mockMvc
        .perform(
            post(STATIONS)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"" + given + "\": \"W1TST\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value(missing));
    verifyNoInteractions(stationClaimService);
  }

  @ParameterizedTest
  @MethodSource("wrongDetails")
  void A26_AC6_wrongOrTooLongDetailsAreRefused(String field, String value) throws Exception {
    mockMvc
        .perform(
            put(STATIONS + "/5")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\": 0, \"" + field + "\": \"" + value + "\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value(field));
    verifyNoInteractions(stationDetailsService);
  }

  static Stream<Arguments> wrongDetails() {
    return Stream.of(
        Arguments.of("changedFirstName", "x".repeat(101)),
        Arguments.of("changedLastName", "x".repeat(101)),
        Arguments.of("district", "x".repeat(101)),
        Arguments.of("credentials", "x".repeat(501)),
        Arguments.of("email", "no-address"),
        Arguments.of("phoneNumber", "12"));
  }

  @Test
  void A26_AC8_aChangeWithoutTheVersionIsRefused() throws Exception {
    mockMvc
        .perform(put(STATIONS + "/5").contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value("version"));
    verifyNoInteractions(stationDetailsService);
  }

  @Test
  void AC7_releasesAStation() throws Exception {
    mockMvc.perform(delete(STATIONS + "/5")).andExpect(status().isNoContent());

    verify(stationClaimService).releaseStation(5);
  }

  @Test
  void AC10_choosesAStation() throws Exception {
    mockMvc
        .perform(
            put("/api/v1/account/current-station")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"stationId\": 6}"))
        .andExpect(status().isNoContent());

    verify(stationClaimService).chooseStation(6);
  }
}
