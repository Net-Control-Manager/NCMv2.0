package com.ncm.app.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.info.BuildProperties;
import org.springframework.test.web.servlet.MockMvc;

class SystemInfoIntegrationTest extends IntegrationTest {

  private final MockMvc mockMvc;
  private final BuildProperties buildProperties;

  @Autowired
  SystemInfoIntegrationTest(MockMvc mockMvc, BuildProperties buildProperties) {
    this.mockMvc = mockMvc;
    this.buildProperties = buildProperties;
  }

  @Test
  void returnsTheRunningBuildsVersion() throws Exception {
    mockMvc
        .perform(get("/api/v1/system/info"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("NCM"))
        .andExpect(jsonPath("$.version").value(buildProperties.getVersion()));
  }
}
