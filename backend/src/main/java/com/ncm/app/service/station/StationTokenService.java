package com.ncm.app.service.station;

import com.ncm.app.config.security.StationCookie;
import com.ncm.app.dao.account.UserAccountRepository;
import com.ncm.app.dao.station.StationRepository;
import com.ncm.app.dao.station.StationTokenRepository;
import com.ncm.app.dao.station.TemporaryStationRepository;
import com.ncm.app.dto.station.CurrentStation;
import com.ncm.app.exception.ConflictException;
import com.ncm.app.model.station.Station;
import com.ncm.app.model.station.StationToken;
import com.ncm.app.model.station.TemporaryStation;
import com.ncm.app.util.Sha256;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Browsers that are signed in with a callsign and no User account (spec A2.2 §3.4). The token never
 * expires here (owner's decision): only signing out, an Admin, a claim of the Station or its
 * deactivation (spec A2.4 AC18) ends it. A temporary Station and its token end together, at the
 * latest after 7 days (spec A2.5 AC20).
 */
@Service
@RequiredArgsConstructor
public class StationTokenService {

  private static final int TOKEN_BYTES = 32;

  private final StationTokenRepository stationTokenRepository;
  private final TemporaryStationRepository temporaryStationRepository;
  private final StationRepository stationRepository;
  private final UserAccountRepository userAccountRepository;
  private final StationTokenMapper stationTokenMapper;
  private final StationCookie stationCookie;
  private final SecureRandom random = new SecureRandom();

  /**
   * Signs this browser in as a Station, and ends the token it had. Refuses a Station that a User
   * has claimed (spec A2.5 AC14). A claim must lock the Station too, so that a sign-in at the same
   * moment can't survive it.
   */
  @Transactional
  public void signIn(long stationId) {
    requireUnclaimed(stationRepository.lockActiveStation(stationId));
    endCurrentToken();
    saveNewToken(hash -> StationToken.ofStation(hash, stationId));
  }

  /** For a temporary Station that was just created. The caller first ends the token of before. */
  @Transactional
  void signInTemporarily(UUID temporaryStationId) {
    saveNewToken(hash -> StationToken.ofTemporaryStation(hash, temporaryStationId));
  }

  /**
   * The Station this browser is signed in as. Only for {@link CurrentStationService}, because a
   * login goes before it.
   */
  @Transactional(readOnly = true)
  Optional<CurrentStation> findSignIn() {
    return stationCookie.getToken().map(Sha256::hexOf).flatMap(this::findWorkingSignIn);
  }

  /**
   * Starts the cookie's 400 days again, or removes a cookie that no longer works. Call this from
   * one request per visit.
   */
  @Transactional
  public void renewSignIn() {
    stationCookie.getToken().ifPresent(this::renew);
  }

  @Transactional
  public void signOut() {
    endCurrentToken();
    stationCookie.clear();
  }

  /** Signs the Station out in every browser, for example when a User claims it. */
  @Transactional
  public void endAll(long stationId) {
    stationTokenRepository.deleteByStation(stationId);
  }

  /** Ends the token of this browser, but leaves its cookie to the caller. */
  @Transactional
  void endCurrentToken() {
    stationCookie
        .getToken()
        .map(Sha256::hexOf)
        .flatMap(stationTokenRepository::findByTokenHash)
        .ifPresent(this::end);
  }

  /** Returns false if there is no such token. */
  @Transactional
  boolean endToken(UUID id) {
    return stationTokenRepository.findById(id).filter(this::end).isPresent();
  }

  /** AC20: a temporary Station ends together with its only token. */
  private boolean end(StationToken token) {
    if (token.getTemporaryStationId() != null) {
      temporaryStationRepository.markDeleted(token.getTemporaryStationId());
    }
    return stationTokenRepository.deleteToken(token.getId()) == 1;
  }

  private void requireUnclaimed(Optional<Station> locked) {
    Station station =
        locked.orElseThrow(() -> new ConflictException("This Station has just ended. Try again."));
    if (userAccountRepository.isClaimed(station.getId())) {
      throw new ConflictException(
          "STATION_CLAIMED", "This callsign belongs to an account. Log in to use it.");
    }
  }

  private void saveNewToken(Function<String, StationToken> newToken) {
    byte[] bytes = new byte[TOKEN_BYTES];
    random.nextBytes(bytes);
    String token = HexFormat.of().formatHex(bytes);
    stationTokenRepository.save(newToken.apply(Sha256.hexOf(token)));
    stationCookie.saveToken(token);
  }

  private void renew(String token) {
    String tokenHash = Sha256.hexOf(token);
    if (findWorkingSignIn(tokenHash).isEmpty()) {
      stationCookie.clear();
      return;
    }
    stationTokenRepository.markUsed(tokenHash, Instant.now());
    stationCookie.saveToken(token);
  }

  private Optional<CurrentStation> findWorkingSignIn(String tokenHash) {
    return stationTokenRepository
        .findSignIn(tokenHash, Instant.now().minus(TemporaryStation.LIFETIME))
        .map(stationTokenMapper::toCurrentStation);
  }
}
