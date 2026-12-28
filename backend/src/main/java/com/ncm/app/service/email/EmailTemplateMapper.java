package com.ncm.app.service.email;

import com.ncm.app.dto.email.EmailLayoutResponse;
import com.ncm.app.dto.email.EmailTemplateResponse;
import com.ncm.app.model.email.EmailLayout;
import com.ncm.app.model.email.EmailTemplate;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface EmailTemplateMapper {

  EmailTemplateResponse toResponse(EmailTemplate template);

  EmailLayoutResponse toResponse(EmailLayout layout);
}
