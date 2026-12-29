package com.ncm.app.controller;

import com.ncm.app.dto.systemstatus.SystemErrorResponse;
import com.ncm.app.dto.systemstatus.SystemErrorSearchRequest;
import com.ncm.app.dto.systemstatus.SystemErrorSummaryResponse;
import com.ncm.app.service.systemstatus.SystemErrorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** What went wrong in NCM, for Admins. */
@RestController
@RequestMapping("/api/v1/admin/system-errors")
@RequiredArgsConstructor
class SystemErrorController {

  private final SystemErrorService systemErrorService;

  /** A POST, because nginx logs the address of every request (decision 0004). */
  @PostMapping("/search")
  PagedModel<SystemErrorSummaryResponse> searchSystemErrors(
      @Valid @RequestBody SystemErrorSearchRequest request, @ParameterObject Pageable pageable) {
    return new PagedModel<>(systemErrorService.searchErrors(request, pageable));
  }

  @GetMapping("/{id}")
  SystemErrorResponse getSystemError(@PathVariable long id) {
    return systemErrorService.getError(id);
  }

  @PostMapping("/{id}/solve")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void solveSystemError(@PathVariable long id) {
    systemErrorService.solveError(id);
  }
}
