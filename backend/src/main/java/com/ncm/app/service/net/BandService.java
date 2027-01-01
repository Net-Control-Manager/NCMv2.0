package com.ncm.app.service.net;

import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dao.net.BandRepository;
import com.ncm.app.dto.DefaultOrCustomEntryResponse;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.service.DefaultOrCustomEntryMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The Bands that a User can choose (spec A3.1 §3.1). */
@Service
@RequiredArgsConstructor
public class BandService {

  private final BandRepository bandRepository;
  private final DefaultOrCustomEntryMapper defaultOrCustomEntryMapper;

  /** The User's own ones first, then the default ones. */
  @PreAuthorize("@accessRules.user()")
  @Transactional(readOnly = true)
  public List<DefaultOrCustomEntryResponse> findBands() {
    return defaultOrCustomEntryMapper.toResponses(
        bandRepository.findActiveForUser(AccountSessions.requireCurrentAccount().id()));
  }

  /** For a Band that the User can't choose, whether or not it exists. */
  public static BusinessRuleException bandUnknown() {
    return new BusinessRuleException(
        "BAND_UNKNOWN", "One of the Bands can't be chosen any more. Choose another one.");
  }
}
