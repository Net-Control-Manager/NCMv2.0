package com.ncm.app.service.account;

import com.ncm.app.dto.account.AccountResponse;
import com.ncm.app.model.account.UserAccount;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface UserAccountMapper {

  AccountResponse toResponse(UserAccount user);
}
