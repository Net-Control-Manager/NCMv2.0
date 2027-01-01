package com.ncm.app.service.systemstatus;

import com.ncm.app.dto.systemstatus.SystemErrorResponse;
import com.ncm.app.dto.systemstatus.SystemErrorSummaryResponse;
import com.ncm.app.model.systemstatus.SystemError;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface SystemErrorMapper {

  SystemErrorResponse toResponse(SystemError error);

  @Mapping(target = "isSolved", source = "solved")
  SystemErrorSummaryResponse toSummary(SystemError error);
}
