package com.ncm.app.service.station;

import com.ncm.app.dto.station.ClaimedStationResponse;
import com.ncm.app.dto.station.CurrentStation;
import com.ncm.app.dto.station.StationDetailsResponse;
import com.ncm.app.dto.station.StationKind;
import com.ncm.app.dto.station.StationResponse;
import com.ncm.app.model.license.LicenseType;
import com.ncm.app.model.station.Station;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ValueMapping;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface StationMapper {

  @Mapping(target = "isLocationMissing", expression = "java(!station.hasLocation())")
  @Mapping(target = "firstName", source = "shownFirstName")
  @Mapping(target = "lastName", source = "shownLastName")
  StationResponse toResponse(Station station);

  @Mapping(target = "kind", source = "licenseType")
  @Mapping(target = "isDeactivated", source = "deactivated")
  ClaimedStationResponse toClaimedStation(Station station);

  @Mapping(target = "licenseFirstName", source = "firstName")
  @Mapping(target = "licenseLastName", source = "lastName")
  StationDetailsResponse toDetails(Station station);

  @ValueMapping(source = "AMATEUR", target = "HAM")
  StationKind toKind(LicenseType licenseType);

  @Mapping(target = "stationId", source = "id")
  @Mapping(target = "temporaryStationId", ignore = true)
  CurrentStation toCurrentStation(Station station);
}
