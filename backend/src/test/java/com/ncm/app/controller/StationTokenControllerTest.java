package com.ncm.app.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.app.dto.station.StationTokenResponse;
import com.ncm.app.dto.station.StationTokenSearchRequest;
import com.ncm.app.service.station.StationTokenManagementService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(StationTokenController.class)
// A slice test has no security setup of its own. StationTokenManagementServiceIntegrationTest tests
// who may call.
@AutoConfigureMockMvc(addFilters = false)
class StationTokenControllerTest {

  private static final String TOKENS = "/api/v1/admin/station-tokens/";
  private static final UUID ID = UUID.randomUUID();

  private final MockMvc mockMvc;

  @MockitoBean private StationTokenManagementService stationTokenManagementService;

  @Autowired
  StationTokenControllerTest(MockMvc mockMvc) {
    this.mockMvc = mockMvc;
  }

  @Test
  void AC7_answersASearchWithAPage() throws Exception {
    StationTokenResponse token = new StationTokenResponse(ID, "W1AW", Instant.now(), Instant.now());
    when(stationTokenManagementService.searchTokens(eq(new StationTokenSearchRequest("W1")), any()))
        .thenReturn(new PageImpl<>(List.of(token)));

    search("{\"callsign\": \"W1\"}")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].id").value(ID.toString()))
        .andExpect(jsonPath("$.page.totalElements").value(1));
  }

  @Test
  void AC7_aSearchWithoutTextIsRefusedNamingTheField() throws Exception {
    search("{}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value("callsign"));
    verifyNoInteractions(stationTokenManagementService);
  }

  @Test
  void AC7_revokesAToken() throws Exception {
    mockMvc.perform(delete(TOKENS + ID)).andExpect(status().isNoContent());

    verify(stationTokenManagementService).revokeToken(ID);
  }

  private ResultActions search(String json) throws Exception {
    return mockMvc.perform(
        post(TOKENS + "search").contentType(MediaType.APPLICATION_JSON).content(json));
  }
}
