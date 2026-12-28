package com.ncm.app.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.VisitorType;
import com.ncm.app.dto.account.CompletePasswordResetRequest;
import com.ncm.app.dto.account.PasswordResetLinkRequest;
import com.ncm.app.dto.account.PasswordResetResponse;
import com.ncm.app.service.account.PasswordResetService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(PasswordResetController.class)
// A slice test has no security setup of its own, and these endpoints are open to everyone.
@AutoConfigureMockMvc(addFilters = false)
class PasswordResetControllerTest {

  private static final String USER_LINK = "/api/v1/password-reset/user-link";
  private static final String ADMIN_LINK = "/api/v1/password-reset/admin-link";
  private static final String COMPLETE = "/api/v1/password-reset/complete";

  private final MockMvc mockMvc;

  @MockitoBean private PasswordResetService passwordResetService;

  @Autowired
  PasswordResetControllerTest(MockMvc mockMvc) {
    this.mockMvc = mockMvc;
  }

  @Test
  void AC13_usersAndAdminsAskForALinkSeparately() throws Exception {
    postJson(USER_LINK, "{\"email\": \"user@example.com\"}")
        .andExpect(status().isAccepted())
        .andExpect(content().string(""));
    postJson(ADMIN_LINK, "{\"email\": \"admin@example.com\"}")
        .andExpect(status().isAccepted())
        .andExpect(content().string(""));

    verify(passwordResetService).requestUserLink(new PasswordResetLinkRequest("user@example.com"));
    verify(passwordResetService)
        .requestAdminLink(new PasswordResetLinkRequest("admin@example.com"));
  }

  @ParameterizedTest
  @ValueSource(strings = {USER_LINK, ADMIN_LINK})
  void AC13_somethingThatIsNotAnAddressIsRefused(String path) throws Exception {
    postJson(path, "{\"email\": \"typo.example.com\"}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value("email"));
    verifyNoInteractions(passwordResetService);
  }

  @Test
  void AC13_theAnswerSaysWhichKindOfAccountItWas() throws Exception {
    when(passwordResetService.completeReset(any(), any()))
        .thenReturn(new PasswordResetResponse(VisitorType.ADMIN));

    postJson(COMPLETE, "{\"token\": \"token\", \"password\": \"a-password\"}")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.account").value("ADMIN"));

    verify(passwordResetService)
        .completeReset(
            new CompletePasswordResetRequest(
                new SecretValue("token"), new SecretValue("a-password")),
            "127.0.0.1");
  }

  @Test
  void AC13_theTokenAndPasswordAreRequired() throws Exception {
    postJson(COMPLETE, "{}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors.length()").value(2));
    verifyNoInteractions(passwordResetService);
  }

  private ResultActions postJson(String path, String json) throws Exception {
    return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json));
  }
}
