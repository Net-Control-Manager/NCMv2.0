package com.ncm.app.controller;

import static org.hamcrest.Matchers.contains;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.app.dto.LoginStep;
import com.ncm.app.dto.SecondStepMethod;
import com.ncm.app.dto.SessionResponse;
import com.ncm.app.dto.VisitorType;
import com.ncm.app.service.SessionService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SessionController.class)
// A slice test has no security setup of its own; AccountSessionsIntegrationTest has the real one.
@AutoConfigureMockMvc(addFilters = false)
class SessionControllerTest {

  private final MockMvc mockMvc;

  @MockitoBean private SessionService sessionService;

  @Autowired
  SessionControllerTest(MockMvc mockMvc) {
    this.mockMvc = mockMvc;
  }

  @Test
  void AC20_tellsWhoTheVisitorIsAndWhichStepTheyOwe() throws Exception {
    when(sessionService.getCurrentSession())
        .thenReturn(
            new SessionResponse(
                VisitorType.USER,
                LoginStep.SECOND_FACTOR,
                List.of(SecondStepMethod.TOTP, SecondStepMethod.EMAIL),
                false,
                "W1AW",
                null));

    mockMvc
        .perform(get("/api/v1/session"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.visitor").value("USER"))
        .andExpect(jsonPath("$.owedStep").value("SECOND_FACTOR"))
        .andExpect(jsonPath("$.secondStepMethods").value(contains("TOTP", "EMAIL")))
        .andExpect(jsonPath("$.areEmailCodesBlocked").value(false))
        .andExpect(jsonPath("$.stationCallsign").value("W1AW"));
  }
}
