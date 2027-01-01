package com.ncm.app.controller;

import com.ncm.app.dto.DefaultOrCustomEntryResponse;
import com.ncm.app.service.group.GroupTypeService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The Group Types that the logged-in User can choose. */
@RestController
@RequestMapping("/api/v1/group-types")
@RequiredArgsConstructor
class GroupTypeController {

  private final GroupTypeService groupTypeService;

  @GetMapping
  List<DefaultOrCustomEntryResponse> getGroupTypes() {
    return groupTypeService.findGroupTypes();
  }
}
