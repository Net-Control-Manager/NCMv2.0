package com.ncm.app.service.account;

import com.ncm.app.dto.account.AdminResponse;
import com.ncm.app.model.account.AdminAccount;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface AdminAccountMapper {

  AdminResponse toResponse(AdminAccount admin, boolean isSetupComplete);
}
