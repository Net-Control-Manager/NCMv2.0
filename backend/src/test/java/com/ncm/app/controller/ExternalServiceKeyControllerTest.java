package com.ncm.app.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.app.dto.ExternalServiceKeyName;
import com.ncm.app.dto.ExternalServiceKeyStatusResponse;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.service.externalservicekey.ExternalServiceKeyService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(ExternalServiceKeyController.class)
// A slice test has no security setup of its own; ExternalServiceKeyServiceIntegrationTest has it.
@AutoConfigureMockMvc(addFilters = false)
class ExternalServiceKeyControllerTest {

  private static final String KEYS = "/api/v1/admin/external-service-keys";
  private static final ExternalServiceKeyStatusResponse STATUS =
      new ExternalServiceKeyStatusResponse(
          ExternalServiceKeyName.SMTP2GO_API_KEY, true, Instant.parse("2026-12-28T12:00:00Z"));

  private final MockMvc mockMvc;

  @MockitoBean private ExternalServiceKeyService externalServiceKeyService;

  @Autowired
  ExternalServiceKeyControllerTest(MockMvc mockMvc) {
    this.mockMvc = mockMvc;
  }

  @Test
  void AC16_listsKeyStatuses() throws Exception {
    when(externalServiceKeyService.listKeyStatuses()).thenReturn(List.of(STATUS));

    mockMvc
        .perform(get(KEYS))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].name").value("SMTP2GO_API_KEY"))
        .andExpect(jsonPath("$[0].isSet").value(true))
        .andExpect(jsonPath("$[0].updatedAt").value("2026-12-28T12:00:00Z"));
  }

  @Test
  void AC16_changesAKeyAndAnswersWithItsStatus() throws Exception {
    when(externalServiceKeyService.updateKey(
            ExternalServiceKeyName.SMTP2GO_API_KEY, new SecretValue("api-new")))
        .thenReturn(STATUS);

    putKey("SMTP2GO_API_KEY", "{\"value\": \"api-new\"}")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("SMTP2GO_API_KEY"));
  }

  @Test
  void AC8_aMissingValueIsRefusedNamingTheField() throws Exception {
    putKey("SMTP2GO_API_KEY", "{\"valeu\": \"api-typo\"}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value("value"))
        .andExpect(content().string(not(containsString("api-typo"))));
    verifyNoInteractions(externalServiceKeyService);
  }

  @Test
  void refusesAKeyThatIsNotOnTheList() throws Exception {
    putKey("OTHER_KEY", "{\"value\": \"api-new\"}").andExpect(status().isBadRequest());
    verifyNoInteractions(externalServiceKeyService);
  }

  private ResultActions putKey(String name, String json) throws Exception {
    return mockMvc.perform(
        put(KEYS + "/" + name).contentType(MediaType.APPLICATION_JSON).content(json));
  }
}
