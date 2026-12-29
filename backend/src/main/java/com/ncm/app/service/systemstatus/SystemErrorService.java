package com.ncm.app.service.systemstatus;

import com.ncm.app.dao.systemstatus.SystemErrorRepository;
import com.ncm.app.dto.systemstatus.SystemErrorKind;
import com.ncm.app.dto.systemstatus.SystemErrorResponse;
import com.ncm.app.dto.systemstatus.SystemErrorSearchRequest;
import com.ncm.app.dto.systemstatus.SystemErrorSummaryResponse;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.AdminActionKind;
import com.ncm.app.model.systemstatus.SystemErrorOccurrence;
import com.ncm.app.service.SortRules;
import com.ncm.app.service.adminaction.AdminActionService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The list of errors in the admin portal (spec A2.7 AC22, AC23). */
@Service
@RequiredArgsConstructor
public class SystemErrorService {

  private static final Set<String> SORT_FIELDS = Set.of("kind", "subject", "occurrences", "lastAt");

  private final SystemErrorRepository systemErrorRepository;
  private final SystemErrorMapper systemErrorMapper;
  private final AdminActionService adminActionService;

  @PreAuthorize("@accessRules.admin()")
  @Transactional(readOnly = true)
  public Page<SystemErrorSummaryResponse> searchErrors(
      SystemErrorSearchRequest request, Pageable pageable) {
    String kind = Optional.ofNullable(request.kind()).map(SystemErrorKind::name).orElse(null);
    return systemErrorRepository
        .search(
            request.text(),
            kind,
            request.isSolved(),
            SortRules.sortedPage(pageable, SORT_FIELDS, "id"))
        .map(systemErrorMapper::toSummary);
  }

  @PreAuthorize("@accessRules.admin()")
  @Transactional(readOnly = true)
  public SystemErrorResponse getError(long id) {
    return systemErrorRepository
        .findById(id)
        .map(systemErrorMapper::toResponse)
        .orElseThrow(() -> new NotFoundException("This error doesn't exist."));
  }

  /** If it happens again, it is open again. */
  @PreAuthorize("@accessRules.adminWithRecentCode()")
  @Transactional
  public void solveError(long id) {
    if (systemErrorRepository.markSolved(id, Instant.now()) == 0) {
      throw new NotFoundException("This error isn't open any more.");
    }
    adminActionService.recordAction(AdminActionKind.SYSTEM_ERROR_SOLVED, Long.toString(id));
  }

  /** Counts each one that is already known. */
  @Transactional
  public void addOccurrences(List<SystemErrorOccurrence> occurrences) {
    occurrences.forEach(systemErrorRepository::addOccurrence);
  }
}
