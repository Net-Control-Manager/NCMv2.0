package com.ncm.app.service.station;

import com.ncm.app.dao.station.StationTokenRepository;
import com.ncm.app.dto.station.StationTokenResponse;
import com.ncm.app.dto.station.StationTokenSearchRequest;
import com.ncm.app.exception.NotFoundException;
import com.ncm.app.model.AdminActionKind;
import com.ncm.app.model.station.TemporaryStation;
import com.ncm.app.service.SortRules;
import com.ncm.app.service.adminaction.AdminActionService;
import com.ncm.app.util.Callsigns;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What Admins do with station tokens (spec A2.2 AC7). */
@Service
@RequiredArgsConstructor
public class StationTokenManagementService {

  /** Not every field: the order of the token hashes, for example, is nobody's business. */
  private static final Set<String> SORT_FIELDS = Set.of("callsign", "createdAt", "lastUsedAt");

  private final StationTokenRepository stationTokenRepository;
  private final StationTokenService stationTokenService;
  private final StationTokenMapper stationTokenMapper;
  private final AdminActionService adminActionService;

  @PreAuthorize("@accessRules.admin()")
  @Transactional(readOnly = true)
  public Page<StationTokenResponse> searchTokens(
      StationTokenSearchRequest request, Pageable pageable) {
    return stationTokenRepository
        .findByCallsignContaining(
            Callsigns.normalize(request.callsign()),
            Instant.now().minus(TemporaryStation.LIFETIME),
            SortRules.sortedPage(pageable, SORT_FIELDS, "id"))
        .map(stationTokenMapper::toResponse);
  }

  @PreAuthorize("@accessRules.adminWithRecentCode()")
  @Transactional
  public void revokeToken(UUID id) {
    if (!stationTokenService.endToken(id)) {
      throw new NotFoundException("This station token doesn't exist.");
    }
    adminActionService.recordAction(AdminActionKind.STATION_TOKEN_REVOKED, id.toString());
  }
}
