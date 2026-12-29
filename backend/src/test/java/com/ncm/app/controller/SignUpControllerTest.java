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
import com.ncm.app.dto.account.CompleteSignUpRequest;
import com.ncm.app.dto.account.SignUpRequest;
import com.ncm.app.service.account.SignUpService;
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

@WebMvcTest(SignUpController.class)
// A slice test has no security setup of its own, and these endpoints are open to everyone.
@AutoConfigureMockMvc(addFilters = false)
class SignUpControllerTest {

  private static final String LINK = "/api/v1/sign-up/link";
  private static final String COMPLETE = "/api/v1/sign-up/complete";

  private final MockMvc mockMvc;

  @MockitoBean private SignUpService signUpService;

  @Autowired
  SignUpControllerTest(MockMvc mockMvc) {
    this.mockMvc = mockMvc;
  }

  @Test
  void AC8_asksOnlyForAnEmailAddress() throws Exception {
    postJson(LINK, "{\"email\": \"a@example.com\"}")
        .andExpect(status().isAccepted())
        .andExpect(content().string(""));
    verify(signUpService).requestLink(new SignUpRequest("a@example.com"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"{}", "{\"email\": \"\"}", "{\"email\": \"typo.example.com\"}"})
  void AC8_somethingThatIsNotAnAddressIsRefused(String json) throws Exception {
    postJson(LINK, json)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value("email"))
        .andExpect(content().string(not(containsString("typo"))));
    verifyNoInteractions(signUpService);
  }

  @Test
  void AC9_thePhoneNumberIsOptional() throws Exception {
    postJson(COMPLETE, "{\"token\": \"token\", \"password\": \"a-password\"}")
        .andExpect(status().isNoContent());
    verify(signUpService)
        .completeSignUp(
            new CompleteSignUpRequest(
                new SecretValue("token"), new SecretValue("a-password"), null));
  }

  @ParameterizedTest
  @ValueSource(strings = {"+1 (402) 555-0100", "402.555.0100", "4025550100"})
  void AC9_aPhoneNumberIsAccepted(String phoneNumber) throws Exception {
    postPhoneNumber(phoneNumber).andExpect(status().isNoContent());
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "call me", "12", "555-0100", "4025550100 4025550100 4025550100"})
  void AC9_somethingThatIsNotAPhoneNumberIsRefused(String phoneNumber) throws Exception {
    postPhoneNumber(phoneNumber)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value("phoneNumber"));
    verifyNoInteractions(signUpService);
  }

  @Test
  void AC9_theTokenAndPasswordAreRequired() throws Exception {
    postJson(COMPLETE, "{}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors.length()").value(2));
    verifyNoInteractions(signUpService);
  }

  private ResultActions postPhoneNumber(String phoneNumber) throws Exception {
    return postJson(
        COMPLETE,
        "{\"token\": \"token\", \"password\": \"a-password\", \"phoneNumber\": \"%s\"}"
            .formatted(phoneNumber));
  }

  private ResultActions postJson(String path, String json) throws Exception {
    return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json));
  }
}
