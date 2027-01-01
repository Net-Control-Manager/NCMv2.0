package com.ncm.app.controller;

import com.ncm.app.dto.systemstatus.SystemLogResponse;
import com.ncm.app.dto.systemstatus.SystemLogSearchRequest;
import com.ncm.app.dto.systemstatus.SystemLogSummaryResponse;
import com.ncm.app.service.systemstatus.SystemLogService;
import jakarta.validation.Valid;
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

/** NCM's log lines, for Admins. */
@RestController
@RequestMapping("/api/v1/admin/system-log-lines")
@RequiredArgsConstructor
class SystemLogController {

  private final SystemLogService systemLogService;

  /** A POST, because nginx logs the address of every request (decision 0004). */
  @PostMapping("/search")
  PagedModel<SystemLogSummaryResponse> searchSystemLog(
      @Valid @RequestBody SystemLogSearchRequest request, @ParameterObject Pageable pageable) {
    return new PagedModel<>(systemLogService.searchLog(request, pageable));
  }

  @GetMapping("/{id}")
  SystemLogResponse getSystemLogLine(@PathVariable long id) {
    return systemLogService.getLogLine(id);
  }
}
