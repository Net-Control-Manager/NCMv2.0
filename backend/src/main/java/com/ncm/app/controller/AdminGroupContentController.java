package com.ncm.app.controller;

import com.ncm.app.dto.group.GroupTextResponse;
import com.ncm.app.dto.net.NetTemplateResponse;
import com.ncm.app.dto.net.RollCallResponse;
import com.ncm.app.service.group.GroupContentService;
import com.ncm.app.service.group.GroupTextKind;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * What Admins see of a Group but can't change (spec A3.7 AC3). So nothing here but GET, also for a
 * deleted Group.
 */
@RestController
@RequestMapping("/api/v1/admin/groups/{groupId}")
@RequiredArgsConstructor
class AdminGroupContentController {

  private final GroupContentService groupContentService;

  @GetMapping(path = "/logo", produces = MediaType.IMAGE_PNG_VALUE)
  byte[] getGroupLogoAsAdmin(@PathVariable UUID groupId) {
    return groupContentService.getLogo(groupId);
  }

  @GetMapping("/preambles")
  List<GroupTextResponse> getPreamblesAsAdmin(@PathVariable UUID groupId) {
    return groupContentService.findTexts(GroupTextKind.PREAMBLE, groupId);
  }

  @GetMapping("/closings")
  List<GroupTextResponse> getClosingsAsAdmin(@PathVariable UUID groupId) {
    return groupContentService.findTexts(GroupTextKind.CLOSING, groupId);
  }

  @GetMapping("/net-templates")
  List<NetTemplateResponse> getNetTemplatesAsAdmin(@PathVariable UUID groupId) {
    return groupContentService.findNetTemplates(groupId);
  }

  @GetMapping("/roll-calls")
  List<RollCallResponse> getRollCallsAsAdmin(@PathVariable UUID groupId) {
    return groupContentService.findRollCalls(groupId);
  }
}
