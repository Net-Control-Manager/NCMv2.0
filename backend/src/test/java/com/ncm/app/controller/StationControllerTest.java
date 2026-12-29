package com.ncm.app.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.app.service.station.StationSignInService;
import com.ncm.app.service.station.StationTokenService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(StationController.class)
// A slice test has no security setup of its own; StationTokenServiceIntegrationTest has the real
// one.
@AutoConfigureMockMvc(addFilters = false)
class StationControllerTest {

  private final MockMvc mockMvc;

  @MockitoBean private StationTokenService stationTokenService;
  @MockitoBean private StationSignInService stationSignInService;

  @Autowired
  StationControllerTest(MockMvc mockMvc) {
    this.mockMvc = mockMvc;
  }

  @Test
  void AC23_signsTheStationOut() throws Exception {
    mockMvc.perform(post("/api/v1/station/sign-out")).andExpect(status().isNoContent());

    verify(stationTokenService).signOut();
  }

  @Test
  void AC14_signsInWithTheCallsignOfTheBody() throws Exception {
    signIn("sign-in", "{\"callsign\": \"W1TST\"}").andExpect(status().isNoContent());

    verify(stationSignInService).signIn("W1TST");
  }

  @Test
  void AC18_signsInTemporarilyWithTheCallsignOfTheBody() throws Exception {
    signIn("temporary-sign-in", "{\"callsign\": \"EMCOMM\"}").andExpect(status().isNoContent());

    verify(stationSignInService).signInTemporarily("EMCOMM");
  }

  @ParameterizedTest
  @ValueSource(strings = {"sign-in", "temporary-sign-in"})
  void aMissingCallsignIsRefused(String path) throws Exception {
    signIn(path, "{}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value("callsign"));

    verifyNoInteractions(stationSignInService);
  }

  private ResultActions signIn(String path, String json) throws Exception {
    return mockMvc.perform(
        post("/api/v1/station/" + path).contentType(MediaType.APPLICATION_JSON).content(json));
  }
}
