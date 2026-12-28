package com.ncm.app.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.app.dto.SystemInfoResponse;
import com.ncm.app.service.SystemInfoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SystemInfoController.class)
// A slice test has no security setup of its own; SystemInfoIntegrationTest runs with the real one.
@AutoConfigureMockMvc(addFilters = false)
class SystemInfoControllerTest {

  private final MockMvc mockMvc;

  @MockitoBean private SystemInfoService systemInfoService;

  @Autowired
  SystemInfoControllerTest(MockMvc mockMvc) {
    this.mockMvc = mockMvc;
  }

  @Test
  void returnsSystemInfo() throws Exception {
    when(systemInfoService.getSystemInfo()).thenReturn(new SystemInfoResponse("NCM", "1.2.3"));

    mockMvc
        .perform(get("/api/v1/system/info"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("NCM"))
        .andExpect(jsonPath("$.version").value("1.2.3"));
  }
}
