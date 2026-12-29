package com.ncm.app.service.station;

import com.ncm.app.dto.station.CurrentStation;
import com.ncm.app.dto.station.StationTokenResponse;
import com.ncm.app.model.station.StationSignIn;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface StationTokenMapper {

  StationTokenResponse toResponse(StationSignIn signIn);

  CurrentStation toCurrentStation(StationSignIn signIn);
}
