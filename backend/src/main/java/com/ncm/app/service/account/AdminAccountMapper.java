package com.ncm.app.service.account;

import com.ncm.app.dto.account.AdminResponse;
import com.ncm.app.model.account.AdminAccount;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface AdminAccountMapper {

  @Mapping(target = "isOwner", source = "admin.owner")
  AdminResponse toResponse(AdminAccount admin, boolean isSetupComplete);
}
