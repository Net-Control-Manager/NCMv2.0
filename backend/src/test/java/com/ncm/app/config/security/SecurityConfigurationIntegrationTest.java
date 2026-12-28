package com.ncm.app.config.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.IntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

class SecurityConfigurationIntegrationTest extends IntegrationTest {

  private static final String LOGOUT = "/api/v1/logout";

  private final MockMvc mockMvc;

  @Autowired
  SecurityConfigurationIntegrationTest(MockMvc mockMvc) {
    this.mockMvc = mockMvc;
  }

  @Test
  void AC3_stateChangingRequestWithoutCsrfTokenGets403() throws Exception {
    mockMvc
        .perform(post(LOGOUT))
        .andExpect(status().isForbidden())
        .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("CSRF_TOKEN_INVALID"));
  }

  @Test
  void AC3_wrongCsrfTokenGets403() throws Exception {
    mockMvc
        .perform(post(LOGOUT).cookie(csrfCookie()).header("X-XSRF-TOKEN", "wrong"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("CSRF_TOKEN_INVALID"));
  }

  @Test
  void AC3_theCookieFromAnyPageSentBackAsAHeaderIsAccepted() throws Exception {
    Cookie csrfCookie = csrfCookie();

    assertThat(csrfCookie.isHttpOnly()).isFalse();
    assertThat(csrfCookie.getSecure()).isTrue();
    assertThat(csrfCookie.getAttribute("SameSite")).isEqualTo("Strict");
    mockMvc
        .perform(post(LOGOUT).cookie(csrfCookie).header("X-XSRF-TOKEN", csrfCookie.getValue()))
        .andExpect(status().isNoContent());
  }

  @Test
  void AC6_notLoggedInGets401OnAnAdminPath() throws Exception {
    mockMvc
        .perform(get("/api/v1/admin/anything"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  void AC6_notPermittedGets403OnAnAdminPath() throws Exception {
    mockMvc
        .perform(get("/api/v1/admin/anything").with(user("user:1").roles("USER")))
        .andExpect(status().isForbidden())
        .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  void aGuestGetsNoSession() throws Exception {
    MockHttpServletResponse response =
        mockMvc.perform(get("/api/v1/system/info")).andReturn().getResponse();

    assertThat(response.getCookies()).extracting(Cookie::getName).containsExactly("XSRF-TOKEN");
  }

  /** nginx decides these for the whole site; a second copy from here could contradict it. */
  @Test
  void leavesTheSiteWideSecurityHeadersToNginx() throws Exception {
    mockMvc
        .perform(get("/api/v1/system/info").secure(true))
        .andExpect(header().doesNotExist("Strict-Transport-Security"))
        .andExpect(header().doesNotExist("X-Content-Type-Options"))
        .andExpect(
            header().string("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate"));
  }

  private Cookie csrfCookie() throws Exception {
    return mockMvc
        .perform(get("/api/v1/system/info"))
        .andReturn()
        .getResponse()
        .getCookie("XSRF-TOKEN");
  }
}
