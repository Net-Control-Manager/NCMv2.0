package com.ncm.app.service.group;

import com.ncm.app.dto.group.GroupTextResponse;
import com.ncm.app.model.group.GroupText;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface GroupTextMapper {

  GroupTextResponse toResponse(GroupText text);
}
