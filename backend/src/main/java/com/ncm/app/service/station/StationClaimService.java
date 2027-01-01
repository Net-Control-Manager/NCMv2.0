package com.ncm.app.service.station;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.config.security.AccountSessions;
import com.ncm.app.dto.station.ClaimStationRequest;
import com.ncm.app.dto.station.ClaimedStationResponse;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.exception.ConflictException;
import com.ncm.app.model.license.LicenseAddress;
import com.ncm.app.util.Callsigns;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

/** What Users do with their own Stations (spec A2.5 §3.1). */
@Service
@RequiredArgsConstructor
public class StationClaimService {

  private final ClaimPauseService claimPauseService;
  private final StationLicenseService stationLicenseService;
  private final StationImportService stationImportService;
  private final ClaimRecordService claimRecordService;

  @PreAuthorize("@accessRules.user()")
  public List<ClaimedStationResponse> findStations() {
    return claimRecordService.findStations(AccountSessions.requireCurrentAccount());
  }

  /**
   * AC1 to AC6. Has no transaction, because creating a Station may look up its address. That
   * happens only after the right address was given.
   */
  @PreAuthorize("@accessRules.user()")
  public ClaimedStationResponse claimStation(ClaimStationRequest request) {
    AccountName user = AccountSessions.requireCurrentAccount();
    String callsign =
        stationLicenseService.findCurrentCallsign(Callsigns.normalize(request.callsign()));
    claimPauseService.countAttempt(user);
    long fccId = requireRightAddress(callsign, request.address());
    claimPauseService.takeBackAttempt(user);
    return claimRecordService.linkStation(user, importStation(callsign, fccId));
  }

  @PreAuthorize("@accessRules.user()")
  public void releaseStation(long stationId) {
    claimRecordService.releaseStation(AccountSessions.requireCurrentAccount(), stationId);
  }

  @PreAuthorize("@accessRules.user()")
  public void chooseStation(long stationId) {
    claimRecordService.chooseStation(AccountSessions.requireCurrentAccount(), stationId);
  }

  /** AC3: the same answer whatever was wrong. Returns the FCC ID of the license. */
  private long requireRightAddress(String callsign, String address) {
    return stationLicenseService
        .findAddress(callsign)
        .filter(licensed -> licensed.matches(address))
        .map(LicenseAddress::fccId)
        .orElseThrow(() ->
            new BusinessRuleException(
                "CLAIM_NOT_VERIFIED", "We were unable to verify this callsign. Please try again."));
  }

  /** The address was checked for one license, and an import may have replaced it since. */
  private long importStation(String callsign, long fccId) {
    long stationId = stationImportService.importStation(callsign).id();
    if (stationId != fccId) {
      throw new ConflictException("This callsign has just got a new holder. Please try again.");
    }
    return stationId;
  }
}
