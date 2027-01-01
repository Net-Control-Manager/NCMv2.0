package com.ncm.app.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ncm.app.dto.account.UserResponse;
import com.ncm.app.dto.account.UserSearchRequest;
import com.ncm.app.service.account.UserManagementService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(UserController.class)
// A slice test has no security setup of its own. UserManagementServiceIntegrationTest tests who may
// call.
@AutoConfigureMockMvc(addFilters = false)
class UserControllerTest {

  private static final String USERS = "/api/v1/admin/users/";
  private static final UUID ID = UUID.randomUUID();
  private static final UserResponse USER =
      new UserResponse(ID, "user@example.com", null, true, false, false, false, List.of());

  private final MockMvc mockMvc;

  @MockitoBean private UserManagementService userManagementService;

  @Autowired
  UserControllerTest(MockMvc mockMvc) {
    this.mockMvc = mockMvc;
  }

  @Test
  void AC7_answersASearchWithAPage() throws Exception {
    when(userManagementService.searchUsers(eq(new UserSearchRequest("user", null)), any()))
        .thenReturn(new PageImpl<>(List.of(USER)));

    search("{\"text\": \"user\"}")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].id").value(ID.toString()))
        .andExpect(jsonPath("$.page.totalElements").value(1));
  }

  @Test
  void AC7_aSearchWithoutTextIsRefusedNamingTheField() throws Exception {
    search("{}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors[0].field").value("text"));
    verifyNoInteractions(userManagementService);
  }

  @Test
  void AC7_suspendsUnsuspendsAndRestoresAUser() throws Exception {
    when(userManagementService.suspendUser(ID)).thenReturn(USER);

    mockMvc
        .perform(post(USERS + ID + "/suspend"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.isSuspended").value(true));
    mockMvc.perform(post(USERS + ID + "/unsuspend")).andExpect(status().isOk());
    mockMvc.perform(post(USERS + ID + "/restore")).andExpect(status().isOk());

    verify(userManagementService).unsuspendUser(ID);
    verify(userManagementService).restoreUser(ID);
  }

  private ResultActions search(String json) throws Exception {
    return mockMvc.perform(
        post(USERS + "search").contentType(MediaType.APPLICATION_JSON).content(json));
  }
}
