package com.ncm.app.service;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.ImpersonationResponse;
import com.ncm.app.dto.LoginStep;
import com.ncm.app.dto.SecondStepMethod;
import com.ncm.app.dto.SessionResponse;
import com.ncm.app.dto.VisitorType;
import com.ncm.app.dto.station.CurrentStation;
import com.ncm.app.service.account.ImpersonationService;
import com.ncm.app.service.login.AccessRules;
import com.ncm.app.service.login.TwoFactorService;
import com.ncm.app.service.station.CurrentStationService;
import com.ncm.app.service.station.StationTokenService;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SessionService {

  private final AccountSessions accountSessions;
  private final AccessRules accessRules;
  private final TwoFactorService twoFactorService;
  private final StationTokenService stationTokenService;
  private final CurrentStationService currentStationService;
  private final ImpersonationService impersonationService;

  /**
   * Tells the frontend who the visitor is and which login step they still owe (spec A2.1 AC20). The
   * frontend asks once per visit, so this also renews the session cookie (AC5) and the station
   * cookie (spec A2.2 AC22).
   */
  public SessionResponse getCurrentSession() {
    Optional<ImpersonationResponse> impersonation = impersonationService.findCurrent();
    accountSessions.renewCookie();
    stationTokenService.renewSignIn();
    Optional<CurrentStation> station = currentStationService.findCurrentStation();
    VisitorType visitorWithoutAccount =
        station.isPresent() ? VisitorType.STATION : VisitorType.GUEST;
    return new SessionResponse(
        currentAccountKind().orElse(visitorWithoutAccount),
        owedStep(),
        secondStepMethods(),
        areEmailCodesBlocked(),
        station.map(CurrentStation::callsign).orElse(null),
        impersonation.orElse(null));
  }

  private LoginStep owedStep() {
    if (accessRules.owesAdminSetup()) {
      return LoginStep.ADMIN_SETUP;
    }
    return accessRules.owesSecondFactor() ? LoginStep.SECOND_FACTOR : LoginStep.NONE;
  }

  private List<SecondStepMethod> secondStepMethods() {
    return AccountSessions.currentAccount().map(twoFactorService::getMethods).orElse(List.of());
  }

  private boolean areEmailCodesBlocked() {
    return AccountSessions.currentAccount()
        .filter(twoFactorService::usesEmailCodes)
        .filter(twoFactorService::mustUseApp)
        .isPresent();
  }

  private static Optional<VisitorType> currentAccountKind() {
    return AccountSessions.currentAccount()
        .map(AccountName::kind)
        .map(kind -> VisitorType.valueOf(kind.name()));
  }
}
