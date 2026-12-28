package com.ncm.app.controller;

import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.app.service.station.StationTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(StationController.class)
// A slice test has no security setup of its own; StationTokenServiceIntegrationTest has the real
// one.
@AutoConfigureMockMvc(addFilters = false)
class StationControllerTest {

  private final MockMvc mockMvc;

  @MockitoBean private StationTokenService stationTokenService;

  @Autowired
  StationControllerTest(MockMvc mockMvc) {
    this.mockMvc = mockMvc;
  }

  @Test
  void AC23_signsTheStationOut() throws Exception {
    mockMvc.perform(post("/api/v1/station/sign-out")).andExpect(status().isNoContent());

    verify(stationTokenService).signOut();
  }
}
