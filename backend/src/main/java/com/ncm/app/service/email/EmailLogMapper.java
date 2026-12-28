package com.ncm.app.service.email;

import com.ncm.app.dto.email.EmailAttachment;
import com.ncm.app.dto.email.EmailAttachmentSummary;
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

  @Mapping(target = "toAddresses", source = "details.to")
  @Mapping(target = "ccAddresses", source = "details.cc")
  @Mapping(target = "bccAddresses", source = "details.bcc")
  @Mapping(target = "replyTo", source = "details.replyTo")
  @Mapping(target = "attachments", source = "details.attachments")
  @Mapping(target = "subject", source = "loggedBody.subject")
  @Mapping(target = "htmlBody", source = "loggedBody.htmlBody")
  @Mapping(target = "textBody", source = "loggedBody.textBody")
  PendingEmail toPendingEmail(OutgoingEmail email);

  @Mapping(target = "sizeBytes", expression = "java(attachment.content().length)")
  EmailAttachmentSummary toSummary(EmailAttachment attachment);

  EmailLogFilter toFilter(EmailLogSearchCriteria criteria);

  EmailLogResponse toResponse(EmailLog emailLog);

  EmailLogSummaryResponse toSummary(EmailLog emailLog);
}
