package com.ncm.app.controller;

import com.ncm.app.dto.email.EmailLogResponse;
import com.ncm.app.dto.email.EmailLogSearchCriteria;
import com.ncm.app.dto.email.EmailLogSummaryResponse;
import com.ncm.app.service.email.EmailLogService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The emails that NCM sent, for Admins. */
@RestController
@RequestMapping("/api/v1/admin/email-log")
@RequiredArgsConstructor
class EmailLogController {

  private final EmailLogService emailLogService;

  /** A POST, because nginx logs the address of every request (decision 0004). */
  @PostMapping("/search")
  PagedModel<EmailLogSummaryResponse> searchEmailLog(
      @Valid @RequestBody EmailLogSearchCriteria request, @ParameterObject Pageable pageable) {
    return new PagedModel<>(emailLogService.searchEmailLogs(request, pageable));
  }

  @GetMapping("/{id}")
  EmailLogResponse getLoggedEmail(@PathVariable UUID id) {
    return emailLogService.getEmailLog(id);
  }
}
