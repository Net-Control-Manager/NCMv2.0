package com.ncm.app.service;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.SessionResponse;
import com.ncm.app.dto.VisitorType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SessionService {

  private final AccountSessions accountSessions;

  /**
   * Tells the frontend who the visitor is. The frontend asks once per visit, so this also renews
   * the session cookie (spec A2.1 AC5).
   */
  public SessionResponse getCurrentSession() {
    accountSessions.renewCookie();
    return new SessionResponse(currentVisitor());
  }

  private static VisitorType currentVisitor() {
    return AccountSessions.currentAccount()
        .map(AccountName::kind)
        .map(kind -> VisitorType.valueOf(kind.name()))
        .orElse(VisitorType.GUEST);
  }
}
