package com.ncm.app.service.account;

import com.ncm.app.dto.account.AccountResponse;
import com.ncm.app.dto.account.UserResponse;
import com.ncm.app.dto.station.ClaimedStationResponse;
import com.ncm.app.model.account.UserAccount;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface UserAccountMapper {

  AccountResponse toResponse(UserAccount user);

  @Mapping(target = "isSuspended", source = "user.suspended")
  @Mapping(target = "isDeleted", source = "user.deleted")
  UserResponse toUserResponse(
      UserAccount user, boolean hasAuthenticatorApp, List<ClaimedStationResponse> stations);
}
