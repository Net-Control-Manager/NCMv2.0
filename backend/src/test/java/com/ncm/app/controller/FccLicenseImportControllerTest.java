package com.ncm.app.controller;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.app.exception.ConflictException;
import com.ncm.app.service.license.LicenseImportManagementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(FccLicenseImportController.class)
// A slice test has no security setup of its own. LicenseImportManagementServiceIntegrationTest
// tests who may call.
@AutoConfigureMockMvc(addFilters = false)
class FccLicenseImportControllerTest {

  private static final String IMPORTS = "/api/v1/admin/fcc-license-imports";

  private final MockMvc mockMvc;

  @MockitoBean private LicenseImportManagementService licenseImportManagementService;

  @Autowired
  FccLicenseImportControllerTest(MockMvc mockMvc) {
    this.mockMvc = mockMvc;
  }

  @Test
  void AC12_answers202() throws Exception {
    mockMvc.perform(post(IMPORTS)).andExpect(status().isAccepted());

    verify(licenseImportManagementService).startImport();
  }

  @Test
  void AC13_answers409WhileAnImportIsRunning() throws Exception {
    doThrow(new ConflictException("IMPORT_RUNNING", "An import is running."))
        .when(licenseImportManagementService)
        .startImport();

    mockMvc
        .perform(post(IMPORTS))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("IMPORT_RUNNING"));
  }
}
