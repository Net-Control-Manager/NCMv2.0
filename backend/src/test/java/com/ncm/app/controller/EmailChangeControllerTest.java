package com.ncm.app.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.account.ChangeEmailRequest;
import com.ncm.app.dto.account.ConfirmEmailChangeRequest;
import com.ncm.app.service.account.EmailChangeService;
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

@WebMvcTest(EmailChangeController.class)
// A slice test has no security setup of its own. EmailChangeServiceIntegrationTest tests who may
// call.
@AutoConfigureMockMvc(addFilters = false)
class EmailChangeControllerTest {

  private static final String REQUEST = "/api/v1/account/email-change";
  private static final String CONFIRM = REQUEST + "/confirm";

  private final MockMvc mockMvc;

  @MockitoBean private EmailChangeService emailChangeService;

  @Autowired
  EmailChangeControllerTest(MockMvc mockMvc) {
    this.mockMvc = mockMvc;
  }

  @Test
  void AC15_theAnswerToARequestIsEmpty() throws Exception {
    postJson(REQUEST, "{\"newEmail\": \"new@example.com\"}")
        .andExpect(status().isAccepted())
        .andExpect(content().string(""));

    verify(emailChangeService).requestChange(new ChangeEmailRequest("new@example.com"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"{}", "{\"newEmail\": \"\"}", "{\"newEmail\": \"typo.example.com\"}"})
  void AC15_somethingThatIsNotAnAddressIsRefused(String json) throws Exception {
    postJson(REQUEST, json)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value("newEmail"))
        .andExpect(content().string(not(containsString("typo"))));
    verifyNoInteractions(emailChangeService);
  }

  @Test
  void AC15_confirmingNeedsTheToken() throws Exception {
    postJson(CONFIRM, "{}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value("token"));
    postJson(CONFIRM, "{\"token\": \"token\"}").andExpect(status().isNoContent());

    verify(emailChangeService)
        .confirmChange(new ConfirmEmailChangeRequest(new SecretValue("token")));
  }

  private ResultActions postJson(String path, String json) throws Exception {
    return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json));
  }
}
