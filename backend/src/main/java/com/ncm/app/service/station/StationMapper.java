package com.ncm.app.service.station;

import com.ncm.app.dto.station.StationResponse;
import com.ncm.app.model.station.Station;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface StationMapper {

  @Mapping(target = "isLocationMissing", expression = "java(!station.hasLocation())")
  StationResponse toResponse(Station station);
}
