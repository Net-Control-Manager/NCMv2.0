package com.ncm.app.service.account;

import com.ncm.app.config.security.AccountKind;
import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.account.UserAccountRepository;
import com.ncm.app.dto.account.UserResponse;
import com.ncm.app.dto.account.UserSearchRequest;
import com.ncm.app.dto.account.UserStatus;
import com.ncm.app.dto.station.ClaimedStationResponse;
import com.ncm.app.model.account.UserAccount;
import com.ncm.app.service.login.TotpService;
import com.ncm.app.service.station.ClaimRecordService;
import com.ncm.app.util.Callsigns;
import com.ncm.app.util.EmailAddresses;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Users with their Stations and 2FA, as Admins see them (spec A2.7 AC4). Doesn't check who is
 * calling: the services that use it do.
 */
@Service
@RequiredArgsConstructor
public class UserListService {

  private final UserAccountRepository userAccountRepository;
  private final ClaimRecordService claimRecordService;
  private final TotpService totpService;
  private final UserAccountMapper userAccountMapper;

  /** Also finds suspended and deleted Users. */
  @Transactional(readOnly = true)
  public Page<UserResponse> searchUsers(UserSearchRequest request, Pageable pageable) {
    Page<UserAccount> users =
        userAccountRepository.search(
            EmailAddresses.normalize(request.text()),
            Callsigns.normalize(request.text()),
            Optional.ofNullable(request.status()).map(UserStatus::name).orElse(null),
            pageable);
    Map<Long, ClaimedStationResponse> stations = findStationsOf(users.getContent());
    return users.map(user -> toResponse(user, stations));
  }

  @Transactional(readOnly = true)
  public UserResponse getUser(UserAccount user) {
    return toResponse(user, findStationsOf(List.of(user)));
  }

  /** By their ID, in one query for the whole page. */
  private Map<Long, ClaimedStationResponse> findStationsOf(List<UserAccount> users) {
    List<Long> stationIds =
        users.stream().map(UserAccount::getStationIds).flatMap(List::stream).toList();
    return claimRecordService.findStations(stationIds).stream()
        .collect(Collectors.toMap(ClaimedStationResponse::id, station -> station));
  }

  private UserResponse toResponse(UserAccount user, Map<Long, ClaimedStationResponse> stations) {
    return userAccountMapper.toUserResponse(
        user,
        totpService.isOn(new AccountName(AccountKind.USER, user.getId())),
        user.getStationIds().stream().map(stations::get).filter(Objects::nonNull).toList());
  }
}
