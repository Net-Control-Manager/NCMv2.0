package com.ncm.app.service.systemstatus;

import com.ncm.app.dto.systemstatus.SystemLogResponse;
import com.ncm.app.dto.systemstatus.SystemLogSummaryResponse;
import com.ncm.app.model.systemstatus.SystemLogEntry;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.Named;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface SystemLogMapper {

  SystemLogResponse toResponse(SystemLogEntry entry);

  @Mapping(target = "firstLine", source = "text", qualifiedByName = "firstLine")
  SystemLogSummaryResponse toSummary(SystemLogEntry entry);

  @Named("firstLine")
  static String firstLine(String text) {
    return text.lines().findFirst().orElse("");
  }
}
