package com.ncm.app.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.account.AccountResponse;
import com.ncm.app.dto.account.ChangePasswordRequest;
import com.ncm.app.dto.account.ChangePhoneNumberRequest;
import com.ncm.app.dto.account.ChangePreferencesRequest;
import com.ncm.app.service.account.OwnAccountService;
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

@WebMvcTest(AccountController.class)
// A slice test has no security setup of its own. OwnAccountServiceIntegrationTest tests who may
// call.
@AutoConfigureMockMvc(addFilters = false)
class AccountControllerTest {

  private static final String PHONE_NUMBER = "/api/v1/account/phone-number";

  private final MockMvc mockMvc;

  @MockitoBean private OwnAccountService ownAccountService;

  @Autowired
  AccountControllerTest(MockMvc mockMvc) {
    this.mockMvc = mockMvc;
  }

  @Test
  void AC14_changesThePhoneNumberAndAnswersWithTheAccount() throws Exception {
    when(ownAccountService.changePhoneNumber(any()))
        .thenReturn(new AccountResponse("a@example.com", "+1 402 555-0100", null));

    putJson(PHONE_NUMBER, "{\"phoneNumber\": \"+1 402 555-0100\"}")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.phoneNumber").value("+1 402 555-0100"));

    verify(ownAccountService).changePhoneNumber(new ChangePhoneNumberRequest("+1 402 555-0100"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "call me", "12", "555-0100", "4025550100 4025550100 4025550100"})
  void AC14_somethingThatIsNotAPhoneNumberIsRefused(String phoneNumber) throws Exception {
    putJson(PHONE_NUMBER, "{\"phoneNumber\": \"%s\"}".formatted(phoneNumber))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value("phoneNumber"))
        .andExpect(jsonPath("$.fieldErrors[0].message").value(startsWith("Enter a valid phone")))
        .andExpect(content().string(not(containsString("call me"))));
    verifyNoInteractions(ownAccountService);
  }

  @Test
  void AC14_theNewPasswordIsRequired() throws Exception {
    putJson("/api/v1/account/password", "{}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value("newPassword"));
    putJson("/api/v1/account/password", "{\"newPassword\": \"a-password\"}")
        .andExpect(status().isNoContent());

    verify(ownAccountService)
        .changePassword(new ChangePasswordRequest(new SecretValue("a-password")));
  }

  @Test
  void AC18_nightModeMustBeOnOrOff() throws Exception {
    putJson("/api/v1/account/preferences", "{}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value("isDarkMode"));
    putJson("/api/v1/account/preferences", "{\"isDarkMode\": true}").andExpect(status().isOk());

    verify(ownAccountService).changePreferences(new ChangePreferencesRequest(true));
  }

  private ResultActions putJson(String path, String json) throws Exception {
    return mockMvc.perform(put(path).contentType(MediaType.APPLICATION_JSON).content(json));
  }
}
