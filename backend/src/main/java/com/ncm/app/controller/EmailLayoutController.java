package com.ncm.app.controller;

import com.ncm.app.dto.email.EmailBody;
import com.ncm.app.dto.email.EmailLayoutResponse;
import com.ncm.app.dto.email.UpdateEmailLayoutRequest;
import com.ncm.app.service.email.EmailTemplateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The one layout around every email, for Admins to edit. */
@RestController
@RequestMapping("/api/v1/admin/email-layout")
@RequiredArgsConstructor
class EmailLayoutController {

  private final EmailTemplateService emailTemplateService;

  @GetMapping
  EmailLayoutResponse getEmailLayout() {
    return emailTemplateService.getLayout();
  }

  @PutMapping
  EmailLayoutResponse updateEmailLayout(@Valid @RequestBody UpdateEmailLayoutRequest request) {
    return emailTemplateService.updateLayout(request);
  }

  /** Saves nothing. */
  @PostMapping("/preview")
  EmailBody previewEmailLayout(@Valid @RequestBody UpdateEmailLayoutRequest request) {
    return emailTemplateService.previewLayoutDraft(request);
  }
}
