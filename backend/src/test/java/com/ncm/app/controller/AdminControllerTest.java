package com.ncm.app.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.account.AcceptAdminInvitationRequest;
import com.ncm.app.dto.account.AdminResponse;
import com.ncm.app.dto.account.AdminSearchRequest;
import com.ncm.app.service.account.AdminInvitationService;
import com.ncm.app.service.account.AdminManagementService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest({AdminController.class, AdminInvitationController.class})
// A slice test has no security setup of its own. AdminManagementServiceIntegrationTest tests who
// may call.
@AutoConfigureMockMvc(addFilters = false)
class AdminControllerTest {

  private static final String ADMINS = "/api/v1/admin/admins";
  private static final UUID ID = UUID.randomUUID();
  private static final AdminResponse ADMIN =
      new AdminResponse(ID, "admin@example.com", "Ada", "Lovelace", null, true, false);

  private final MockMvc mockMvc;

  @MockitoBean private AdminManagementService adminManagementService;
  @MockitoBean private AdminInvitationService adminInvitationService;

  @Autowired
  AdminControllerTest(MockMvc mockMvc) {
    this.mockMvc = mockMvc;
  }

  @Test
  void A27_AC2_givesOnePageOfTheAdminsThatMatch() throws Exception {
    Pageable secondPage = PageRequest.of(1, 5, Sort.by("lastName").descending());
    when(adminManagementService.searchAdmins(new AdminSearchRequest("ada", true), secondPage))
        .thenReturn(new PageImpl<>(List.of(ADMIN), secondPage, 6));

    mockMvc
        .perform(
            json(
                post(ADMINS + "/search?page=1&size=5&sort=lastName,desc"),
                "{\"text\": \"ada\", \"isSetupComplete\": true}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].id").value(ID.toString()))
        .andExpect(jsonPath("$.content[0].isSetupComplete").value(true))
        .andExpect(jsonPath("$.page.totalPages").value(2));
  }

  @Test
  void AC6_changesAndRemovesAnAdmin() throws Exception {
    when(adminManagementService.changeAdmin(any(), any())).thenReturn(ADMIN);

    mockMvc
        .perform(json(put(ADMINS + "/" + ID), "{\"firstName\": \"Ada\", \"lastName\": \"L\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.firstName").value("Ada"));
    mockMvc.perform(delete(ADMINS + "/" + ID)).andExpect(status().isNoContent());

    verify(adminManagementService).removeAdmin(ID);
  }

  @Test
  void AC6_acceptsAnInvitation() throws Exception {
    mockMvc
        .perform(
            json(
                post("/api/v1/admin-invitation/accept"),
                "{\"token\": \"a-token\", \"password\": \"secret\"}"))
        .andExpect(status().isNoContent());

    verify(adminInvitationService)
        .acceptInvitation(
            new AcceptAdminInvitationRequest(
                new SecretValue("a-token"), new SecretValue("secret")));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "/search | {} | text",
        "/invitations | {\"email\": \"typo.example.com\"} | email",
        "/invitations | {} | email",
        "/00000000-0000-0000-0000-000000000000/email-change | {\"newEmail\": \"typo\"} | newEmail",
        "/email-change/confirm | {} | token",
      })
  void refusesAWrongRequestNamingTheField(String path, String body, String field) throws Exception {
    mockMvc
        .perform(json(post(ADMINS + path), body))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value(field))
        .andExpect(content().string(not(containsString("typo"))));
    verifyNoInteractions(adminManagementService);
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "{\"firstName\": \" \", \"lastName\": \"L\"} | firstName",
        "{\"firstName\": \"Ada\", \"lastName\": \"L\", \"phoneNumber\": \"call me\"} | phoneNumber",
        "{\"firstName\": \"Ada\", \"lastName\": \"L\", \"phoneNumber\": \"555-0100\"} | phoneNumber",
      })
  void refusesWrongDetailsNamingTheField(String body, String field) throws Exception {
    mockMvc
        .perform(json(put(ADMINS + "/" + ID), body))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value(field));
    verifyNoInteractions(adminManagementService);
  }

  private static MockHttpServletRequestBuilder json(
      MockHttpServletRequestBuilder request, String body) {
    return request.contentType(MediaType.APPLICATION_JSON).content(body);
  }
}
