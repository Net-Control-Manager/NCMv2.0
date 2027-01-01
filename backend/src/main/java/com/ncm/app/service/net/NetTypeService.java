package com.ncm.app.service.net;

import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dao.net.NetTypeRepository;
import com.ncm.app.dto.DefaultOrCustomEntryResponse;
import com.ncm.app.service.DefaultOrCustomEntryMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The Net Types that a User can choose (spec A3.1 §3.1). */
@Service
@RequiredArgsConstructor
public class NetTypeService {

  private final NetTypeRepository netTypeRepository;
  private final DefaultOrCustomEntryMapper defaultOrCustomEntryMapper;

  /** The User's own ones first, then the default ones. */
  @PreAuthorize("@accessRules.user()")
  @Transactional(readOnly = true)
  public List<DefaultOrCustomEntryResponse> findNetTypes() {
    return defaultOrCustomEntryMapper.toResponses(
        netTypeRepository.findActiveForUser(AccountSessions.requireCurrentAccount().id()));
  }
}
