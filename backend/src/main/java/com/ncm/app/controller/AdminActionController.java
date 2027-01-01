package com.ncm.app.controller;

import com.ncm.app.dto.AdminActionResponse;
import com.ncm.app.dto.AdminActionSearchRequest;
import com.ncm.app.service.adminaction.AdminActionLogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** What Admins did, for Admins. Nothing here can be changed. */
@RestController
@RequestMapping("/api/v1/admin/admin-actions")
@RequiredArgsConstructor
class AdminActionController {

  private final AdminActionLogService adminActionLogService;

  /** A POST, because nginx logs the address of every request, and a search can hold an email. */
  @PostMapping("/search")
  PagedModel<AdminActionResponse> searchAdminActions(
      @Valid @RequestBody AdminActionSearchRequest request, @ParameterObject Pageable pageable) {
    return new PagedModel<>(adminActionLogService.searchActions(request, pageable));
  }
}
