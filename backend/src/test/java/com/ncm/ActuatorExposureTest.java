package com.ncm;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ActuatorExposureTest {

  private final MockMvc mockMvc;

  @Autowired
  ActuatorExposureTest(MockMvc mockMvc) {
    this.mockMvc = mockMvc;
  }

  @Test
  void exposesHealth() throws Exception {
    mockMvc
        .perform(get("/actuator/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("UP"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"/actuator/info", "/actuator/env", "/actuator/beans"})
  void hidesOtherEndpoints(String path) throws Exception {
    mockMvc.perform(get(path)).andExpect(status().isNotFound());
  }
}
