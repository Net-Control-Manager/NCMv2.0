package com.ncm.app.controller;

import com.ncm.app.dto.email.EmailBody;
import com.ncm.app.dto.email.EmailTemplateResponse;
import com.ncm.app.dto.email.EmailTemplateSearchRequest;
import com.ncm.app.dto.email.EmailTemplateSummaryResponse;
import com.ncm.app.dto.email.UpdateEmailTemplateRequest;
import com.ncm.app.service.email.EmailTemplateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The emails that NCM sends, for Admins to edit. */
@RestController
@RequestMapping("/api/v1/admin/email-templates")
@RequiredArgsConstructor
class EmailTemplateController {

  private final EmailTemplateService emailTemplateService;

  /** A POST, because nginx logs the address of every request (decision 0004). */
  @PostMapping("/search")
  PagedModel<EmailTemplateSummaryResponse> searchEmailTemplates(
      @Valid @RequestBody EmailTemplateSearchRequest request, @ParameterObject Pageable pageable) {
    return new PagedModel<>(emailTemplateService.searchTemplates(request, pageable));
  }

  @GetMapping("/{templateKey}")
  EmailTemplateResponse getEmailTemplate(@PathVariable String templateKey) {
    return emailTemplateService.getTemplate(templateKey);
  }

  @PutMapping("/{templateKey}")
  EmailTemplateResponse updateEmailTemplate(
      @PathVariable String templateKey, @Valid @RequestBody UpdateEmailTemplateRequest request) {
    return emailTemplateService.updateTemplate(templateKey, request);
  }

  /** Saves nothing. */
  @PostMapping("/{templateKey}/preview")
  EmailBody previewEmailTemplate(
      @PathVariable String templateKey, @Valid @RequestBody UpdateEmailTemplateRequest request) {
    return emailTemplateService.previewTemplateDraft(templateKey, request);
  }
}
