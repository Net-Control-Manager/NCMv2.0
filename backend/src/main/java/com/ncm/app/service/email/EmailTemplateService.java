package com.ncm.app.service.email;

import com.ncm.app.dao.email.EmailLayoutRepository;
import com.ncm.app.dao.email.EmailTemplateRepository;
import com.ncm.app.dto.email.EmailBody;
import com.ncm.app.dto.email.EmailLayoutResponse;
import com.ncm.app.dto.email.EmailTemplateResponse;
import com.ncm.app.dto.email.EmailTemplateSearchRequest;
import com.ncm.app.dto.email.EmailTemplateSummaryResponse;
import com.ncm.app.dto.email.RenderedTemplate;
import com.ncm.app.dto.email.UpdateEmailLayoutRequest;
import com.ncm.app.dto.email.UpdateEmailTemplateRequest;
import com.ncm.app.exception.ConflictException;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.AdminActionKind;
import com.ncm.app.model.email.EmailLayout;
import com.ncm.app.model.email.EmailTemplate;
import com.ncm.app.service.SortRules;
import com.ncm.app.service.adminaction.AdminActionService;
import com.ncm.app.service.email.EmailTemplateRenderer.LayoutText;
import com.ncm.app.service.email.EmailTemplateRenderer.TemplateText;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Email templates and their layout: rendering for sending, and the reads, edits and previews the
 * admin portal (A2.7) needs (spec A1.3 §3.3, deliverable 1).
 */
@Service
@RequiredArgsConstructor
public class EmailTemplateService {

  private static final Set<String> SORT_FIELDS = Set.of("templateKey", "updatedAt");
  private static final String LAYOUT_SUBJECT = "layout";
  private static final String CHANGED_FIRST =
      "Someone else changed this first. Reload and try again.";

  private final EmailTemplateRepository emailTemplateRepository;
  private final EmailLayoutRepository emailLayoutRepository;
  private final EmailTemplateRenderer emailTemplateRenderer;
  private final EmailTemplateMapper emailTemplateMapper;
  private final AdminActionService adminActionService;

  @PreAuthorize("@accessRules.admin()")
  @Transactional(readOnly = true)
  public Page<EmailTemplateSummaryResponse> searchTemplates(
      EmailTemplateSearchRequest request, Pageable pageable) {
    return emailTemplateRepository
        .search(request.text(), SortRules.sortedPage(pageable, SORT_FIELDS, "id"))
        .map(emailTemplateMapper::toSummary);
  }

  @PreAuthorize("@accessRules.admin()")
  @Transactional(readOnly = true)
  public EmailTemplateResponse getTemplate(String templateKey) {
    return emailTemplateMapper.toResponse(requireTemplate(templateKey));
  }

  /**
   * Saves an Admin's edit if NCM can send the result and nobody changed the template since (A1.3
   * AC8, A2.7 AC26).
   */
  @PreAuthorize("@accessRules.adminWithRecentCode()")
  @Transactional
  public EmailTemplateResponse updateTemplate(
      String templateKey, UpdateEmailTemplateRequest request) {
    EmailTemplate template = requireTemplate(templateKey);
    requireUnchangedSince(template.getVersion(), request.version());
    renderDraft(template, request);
    template.setSubjectTemplate(request.subjectTemplate());
    template.setHtmlTemplate(request.htmlTemplate());
    template.setTextTemplate(request.textTemplate());
    template.setUpdatedAt(Instant.now());
    adminActionService.recordAction(AdminActionKind.EMAIL_TEMPLATE_CHANGED, templateKey);
    return emailTemplateMapper.toResponse(emailTemplateRepository.saveAndFlush(template));
  }

  @PreAuthorize("@accessRules.admin()")
  @Transactional(readOnly = true)
  public EmailLayoutResponse getLayout() {
    return emailTemplateMapper.toResponse(requireLayout());
  }

  /**
   * Saves an Admin's edit of the layout if it works and nobody changed it since (A1.3 AC8, AC9).
   */
  @PreAuthorize("@accessRules.adminWithRecentCode()")
  @Transactional
  public EmailLayoutResponse updateLayout(UpdateEmailLayoutRequest request) {
    EmailLayout layout = requireLayout();
    requireUnchangedSince(layout.getVersion(), request.version());
    renderLayoutDraft(request);
    layout.setHtmlLayout(request.htmlLayout());
    layout.setTextLayout(request.textLayout());
    layout.setUpdatedAt(Instant.now());
    adminActionService.recordAction(AdminActionKind.EMAIL_LAYOUT_CHANGED, LAYOUT_SUBJECT);
    return emailTemplateMapper.toResponse(emailLayoutRepository.saveAndFlush(layout));
  }

  /**
   * Renders a saved template inside the layout (A1.3 AC8, AC9). Codes and links that give access
   * must be passed as {@link com.ncm.app.dto.SecretValue}, so the email log hides them (AC18).
   */
  @Transactional(readOnly = true)
  public RenderedTemplate renderTemplate(String templateKey, Map<String, ?> values) {
    EmailTemplate template = requireTemplate(templateKey);
    TemplateText text =
        new TemplateText(
            template.getSubjectTemplate(), template.getHtmlTemplate(), template.getTextTemplate());
    LayoutText layout = layoutText();
    return new RenderedTemplate(
        emailTemplateRenderer.render(text, layout, values),
        emailTemplateRenderer.renderForLog(text, layout, values));
  }

  /**
   * Renders an unsaved edit with sample values, for the admin portal's side-by-side preview (A1.3
   * AC8). Refuses what couldn't be saved, so an Admin sees a mistake while typing.
   */
  @PreAuthorize("@accessRules.admin()")
  @Transactional(readOnly = true)
  public EmailBody previewTemplateDraft(String templateKey, UpdateEmailTemplateRequest draft) {
    return renderDraft(requireTemplate(templateKey), draft);
  }

  /** The same for the layout, around a made-up email. */
  @PreAuthorize("@accessRules.admin()")
  public EmailBody previewLayoutDraft(UpdateEmailLayoutRequest draft) {
    return renderLayoutDraft(draft);
  }

  private EmailBody renderDraft(EmailTemplate template, UpdateEmailTemplateRequest draft) {
    TemplateText text =
        new TemplateText(draft.subjectTemplate(), draft.htmlTemplate(), draft.textTemplate());
    emailTemplateRenderer.requireValidSyntax(text.subject(), text.html(), text.text());
    EmailTemplateRules.requireAllowedTags(
        text, template.getSampleValues(), template.getRequiredValues());
    return emailTemplateRenderer.render(text, layoutText(), template.getSampleValues());
  }

  private EmailBody renderLayoutDraft(UpdateEmailLayoutRequest draft) {
    LayoutText layout = new LayoutText(draft.htmlLayout(), draft.textLayout());
    emailTemplateRenderer.requireValidSyntax(layout.html(), layout.text());
    EmailTemplateRules.requireAllowedTags(layout);
    return emailTemplateRenderer.renderSampleEmail(layout);
  }

  private LayoutText layoutText() {
    EmailLayout layout = requireLayout();
    return new LayoutText(layout.getHtmlLayout(), layout.getTextLayout());
  }

  private EmailTemplate requireTemplate(String templateKey) {
    return emailTemplateRepository
        .findByTemplateKey(templateKey)
        .orElseThrow(() -> new NotFoundException("Email template " + templateKey + " not found."));
  }

  private EmailLayout requireLayout() {
    return emailLayoutRepository
        .findById(EmailLayout.ONLY_ID)
        .orElseThrow(() -> new IllegalStateException("The email layout is missing"));
  }

  private static void requireUnchangedSince(long currentVersion, long editedVersion) {
    if (currentVersion != editedVersion) {
      throw new ConflictException(CHANGED_FIRST);
    }
  }
}
