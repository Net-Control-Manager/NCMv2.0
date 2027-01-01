package com.ncm.app.controller;

import com.ncm.app.service.account.ImpersonationService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Lets an Admin act as a User (spec A2.7 AC9 to AC13). */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class ImpersonationController {

  private final ImpersonationService impersonationService;

  @PostMapping("/admin/users/{id}/impersonate")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void startImpersonation(@PathVariable UUID id) {
    impersonationService.start(id);
  }

  /** Not an Admin path, because the Admin has no Admin rights at that moment. */
  @PostMapping("/impersonation/stop")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void stopImpersonation() {
    impersonationService.stop();
  }
}
