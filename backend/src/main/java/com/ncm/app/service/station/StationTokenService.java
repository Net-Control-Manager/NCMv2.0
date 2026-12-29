package com.ncm.app.service.station;

import com.ncm.app.config.security.StationCookie;
import com.ncm.app.dao.station.StationTokenRepository;
import com.ncm.app.model.station.StationToken;
import com.ncm.app.util.Callsigns;
import com.ncm.app.util.Sha256;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Browsers that are signed in with a callsign and no User account (spec A2.2 §3.4). The token never
 * expires here (owner's decision): only signing out, an Admin, a claim of the callsign or the
 * deactivation of its Station (spec A2.4 AC18) ends it.
 */
@Service
@RequiredArgsConstructor
public class StationTokenService {

  private static final int TOKEN_BYTES = 32;

  private final StationTokenRepository stationTokenRepository;
  private final StationCookie stationCookie;
  private final SecureRandom random = new SecureRandom();

  /**
   * Signs this browser in with a callsign, and ends the token it had. Doesn't check whether the
   * visitor may use the callsign: the caller does.
   */
  @Transactional
  public void signIn(String callsign) {
    endCurrentToken();
    byte[] bytes = new byte[TOKEN_BYTES];
    random.nextBytes(bytes);
    String token = HexFormat.of().formatHex(bytes);
    stationTokenRepository.save(
        new StationToken(Sha256.hexOf(token), Callsigns.normalize(callsign), Instant.now()));
    stationCookie.saveToken(token);
  }

  /**
   * The callsign this browser is signed in with, or empty. Also starts the cookie's 400 days again,
   * or removes a cookie that no longer works. Call this from one request per visit.
   */
  @Transactional
  public Optional<String> renewSignIn() {
    return stationCookie.getToken().flatMap(this::renew);
  }

  @Transactional
  public void signOut() {
    endCurrentToken();
    stationCookie.clear();
  }

  /** Signs the callsign out in every browser, for example when a User claims it. */
  @Transactional
  public void endAll(String callsign) {
    stationTokenRepository.deleteByCallsign(Callsigns.normalize(callsign));
  }

  private Optional<String> renew(String token) {
    String tokenHash = Sha256.hexOf(token);
    if (stationTokenRepository.markUsed(tokenHash, Instant.now()) == 0) {
      stationCookie.clear();
      return Optional.empty();
    }
    stationCookie.saveToken(token);
    return stationTokenRepository.findCallsign(tokenHash);
  }

  private void endCurrentToken() {
    stationCookie.getToken().map(Sha256::hexOf).ifPresent(stationTokenRepository::deleteByHash);
  }
}
