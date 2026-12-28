package com.ncm.app.service.email;

import com.ncm.app.dto.email.EmailLogResponse;
import com.ncm.app.dto.email.EmailLogSearchCriteria;
import com.ncm.app.dto.email.EmailLogSummaryResponse;
import com.ncm.app.dto.email.PendingEmail;
import com.ncm.app.model.email.EmailLog;
import com.ncm.app.model.email.EmailLogFilter;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface EmailLogMapper {

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "createdAt", ignore = true)
  @Mapping(target = "status", ignore = true)
  @Mapping(target = "statusChangedAt", ignore = true)
  @Mapping(target = "providerEmailId", ignore = true)
  @Mapping(target = "failureReason", ignore = true)
  EmailLog toEntity(PendingEmail pendingEmail);

  EmailLogFilter toFilter(EmailLogSearchCriteria criteria);

  EmailLogResponse toResponse(EmailLog emailLog);

  EmailLogSummaryResponse toSummary(EmailLog emailLog);
}
