package com.ncm.app.service.net;

import com.ncm.app.dto.net.RollCallResponse;
import com.ncm.app.model.net.RollCall;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface RollCallMapper {

  RollCallResponse toResponse(RollCall rollCall);
}
