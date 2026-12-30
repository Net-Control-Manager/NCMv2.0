package com.ncm.app.service;

import com.ncm.app.dto.DashboardResponse;
import com.ncm.app.dto.ExternalServiceKeyName;
import com.ncm.app.model.DashboardCounts;
import java.time.Instant;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface DashboardMapper {

  DashboardResponse toResponse(
      DashboardCounts counts,
      List<ExternalServiceKeyName> missingKeys,
      Instant amateurFileDate,
      Instant gmrsFileDate);
}
