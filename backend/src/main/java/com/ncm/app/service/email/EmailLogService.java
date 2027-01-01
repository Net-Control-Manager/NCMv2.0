package com.ncm.app.service.email;

import com.ncm.app.config.EmailLogSettings;
import com.ncm.app.dao.email.EmailLogRepository;
import com.ncm.app.dto.email.EmailLogResponse;
import com.ncm.app.dto.email.EmailLogSearchCriteria;
import com.ncm.app.dto.email.EmailLogSummaryResponse;
import com.ncm.app.dto.email.PendingEmail;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.email.EmailLog;
import com.ncm.app.model.email.EmailLogStatus;
import com.ncm.app.service.SortRules;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The email log (spec A1.3 deliverable 2): every email, with everything about it, in the database.
 * Syslog lines carry only the log id, so no personal data reaches them; an Admin matches the id to
 * the database entry.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailLogService {

  static final String STATUS_UNKNOWN = "EMAIL_LOG_STATUS_UNKNOWN";
  private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt");
  private static final Map<String, String> SORT_COLUMNS =
      Map.of(
          "createdAt", "created_at",
          "status", "status",
          "subject", "subject",
          "templateKey", "template_key");

  private final EmailLogRepository emailLogRepository;
  private final EmailLogMapper emailLogMapper;
  private final EmailLogSettings emailLogSettings;

  /** Logs an email before it is sent, so even a send that crashes leaves a record (A1.3 AC10). */
  @Transactional
  public UUID recordPending(PendingEmail pendingEmail) {
    EmailLog emailLog = emailLogMapper.toEntity(pendingEmail);
    emailLog.markPending(Instant.now());
    UUID id = emailLogRepository.save(emailLog).getId();
    log.info("Email {} recorded as PENDING", id);
    return id;
  }

  @Transactional
  public void markSent(UUID emailLogId, String providerEmailId) {
    requireEmailLog(emailLogId).markSent(providerEmailId, Instant.now());
    log.info("Email {} SENT, provider email ID {}", emailLogId, providerEmailId);
  }

  /** {@code failureReason} goes to the database only, never to the syslog. */
  @Transactional
  public void markFailed(UUID emailLogId, String failureReason) {
    requireEmailLog(emailLogId).markFailed(failureReason, Instant.now());
    log.warn("Email {} FAILED", emailLogId);
  }

  /**
   * Newest first, unless the caller sorts by something else. Every criterion is optional (A1.3
   * AC11).
   */
  @PreAuthorize("@accessRules.admin()")
  @Transactional(readOnly = true)
  public Page<EmailLogSummaryResponse> searchEmailLogs(
      EmailLogSearchCriteria criteria, Pageable pageable) {
    requireKnownStatus(criteria.status());
    Pageable newestFirst =
        PageRequest.of(
            pageable.getPageNumber(), pageable.getPageSize(), pageable.getSortOr(NEWEST_FIRST));
    return emailLogRepository
        .searchEmailLogs(
            emailLogMapper.toFilter(criteria),
            SortRules.sortedPageOfColumns(newestFirst, SORT_COLUMNS, "id"))
        .map(emailLogMapper::toSummary);
  }

  @PreAuthorize("@accessRules.admin()")
  @Transactional(readOnly = true)
  public EmailLogResponse getEmailLog(UUID emailLogId) {
    return emailLogMapper.toResponse(requireEmailLog(emailLogId));
  }

  /** Deletes logs older than the retention setting, if there is one (A1.3 AC17). */
  @Transactional
  public void deleteExpiredEmailLogs() {
    if (emailLogSettings.isKeptForever()) {
      return;
    }
    Instant cutoff = Instant.now().minus(Duration.ofDays(emailLogSettings.retentionDays()));
    int deletedCount = emailLogRepository.deleteCreatedBefore(cutoff);
    log.info("Deleted {} expired email logs", deletedCount);
  }

  private EmailLog requireEmailLog(UUID emailLogId) {
    return emailLogRepository
        .findById(emailLogId)
        .orElseThrow(() -> new NotFoundException("Email " + emailLogId + " not found."));
  }

  private static void requireKnownStatus(String status) {
    boolean isKnown =
        status == null
            || Arrays.stream(EmailLogStatus.values())
                .anyMatch(known -> known.name().equals(status));
    if (!isKnown) {
      throw new BusinessRuleException(STATUS_UNKNOWN, "Unknown email status " + status + ".");
    }
  }
}
