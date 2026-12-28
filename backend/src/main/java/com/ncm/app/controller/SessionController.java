package com.ncm.app.controller;

import com.ncm.app.dto.SessionResponse;
import com.ncm.app.service.SessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/session")
@RequiredArgsConstructor
class SessionController {

  private final SessionService sessionService;

  @GetMapping
  SessionResponse getSession() {
    return sessionService.getCurrentSession();
  }
}
