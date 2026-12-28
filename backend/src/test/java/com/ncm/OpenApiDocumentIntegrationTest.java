package com.ncm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

/** Writes the OpenAPI document that the frontend generates its API client from. */
class OpenApiDocumentIntegrationTest extends IntegrationTest {

  private static final Path DOCUMENT = Path.of("target", "openapi.json");

  private final MockMvc mockMvc;

  @Autowired
  OpenApiDocumentIntegrationTest(MockMvc mockMvc) {
    this.mockMvc = mockMvc;
  }

  @Test
  void writesOpenApiDocument() throws Exception {
    String document =
        mockMvc
            .perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

    assertThat(document)
        .contains("/api/v1/system/info")
        .contains("/api/v1/admin/login", "/api/v1/login/second-factor", "/api/v1/logout");
    Files.writeString(DOCUMENT, document);
  }
}
