package com.ncm.app.service;

import com.ncm.app.dao.DashboardRepository;
import com.ncm.app.dao.license.LicenseRepository;
import com.ncm.app.dto.DashboardResponse;
import com.ncm.app.dto.ExternalServiceKeyName;
import com.ncm.app.dto.ExternalServiceKeyStatusResponse;
import com.ncm.app.model.DashboardCounts;
import com.ncm.app.model.license.LicenseType;
import com.ncm.app.model.station.TemporaryStation;
import com.ncm.app.service.externalservicekey.ExternalServiceKeyService;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

/** The admin dashboard (spec A2.7 AC19). Without a transaction: it reads two databases. */
@Service
@RequiredArgsConstructor
public class DashboardService {

  private static final Duration RECENT = Duration.ofDays(7);

  private final DashboardRepository dashboardRepository;
  private final LicenseRepository licenseRepository;
  private final ExternalServiceKeyService externalServiceKeyService;
  private final DashboardMapper dashboardMapper;

  @PreAuthorize("@accessRules.admin()")
  public DashboardResponse getDashboard() {
    Instant now = Instant.now();
    DashboardCounts counts =
        dashboardRepository.count(now.minus(RECENT), now.minus(TemporaryStation.LIFETIME));
    return dashboardMapper.toResponse(
        counts,
        findMissingKeys(),
        licenseRepository.findFileDate(LicenseType.AMATEUR).orElse(null),
        licenseRepository.findFileDate(LicenseType.GMRS).orElse(null));
  }

  private List<ExternalServiceKeyName> findMissingKeys() {
    return externalServiceKeyService.listKeyStatuses().stream()
        .filter(status -> status.updatedAt() == null)
        .map(ExternalServiceKeyStatusResponse::name)
        .toList();
  }
}
