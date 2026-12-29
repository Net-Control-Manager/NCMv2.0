package com.ncm.app.service.systemstatus;

import com.ncm.app.dao.systemstatus.SystemLogRepository;
import com.ncm.app.dto.systemstatus.SystemLogLevel;
import com.ncm.app.dto.systemstatus.SystemLogResponse;
import com.ncm.app.dto.systemstatus.SystemLogSearchRequest;
import com.ncm.app.dto.systemstatus.SystemLogSummaryResponse;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.service.SortRules;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The system log in the admin portal (spec A2.7 AC20). */
@Slf4j
@Service
@RequiredArgsConstructor
public class SystemLogService {

  static final Duration RETENTION = Duration.ofDays(90);

  /** The IDs have the order of the lines, also of those with the same time. */
  private static final Map<String, String> SORT_FIELDS =
      Map.of("loggedAt", "id", "level", "level", "source", "source");

  private final SystemLogRepository systemLogRepository;
  private final SystemLogMapper systemLogMapper;

  @PreAuthorize("@accessRules.admin()")
  @Transactional(readOnly = true)
  public Page<SystemLogSummaryResponse> searchLog(
      SystemLogSearchRequest request, Pageable pageable) {
    String level = Optional.ofNullable(request.level()).map(SystemLogLevel::name).orElse(null);
    return systemLogRepository
        .search(request.text(), level, SortRules.sortedPageOfColumns(pageable, SORT_FIELDS, "id"))
        .map(systemLogMapper::toSummary);
  }

  @PreAuthorize("@accessRules.admin()")
  @Transactional(readOnly = true)
  public SystemLogResponse getLogLine(long id) {
    return systemLogRepository
        .findById(id)
        .map(systemLogMapper::toResponse)
        .orElseThrow(() -> new NotFoundException("This log line doesn't exist any more."));
  }

  @Transactional
  public void deleteExpiredLines() {
    int deletedCount = systemLogRepository.deleteLoggedBefore(Instant.now().minus(RETENTION));
    log.info("Deleted {} expired log lines", deletedCount);
  }
}
