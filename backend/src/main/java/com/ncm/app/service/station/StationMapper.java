package com.ncm.app.service.station;

import com.ncm.app.dto.station.ClaimedStationResponse;
import com.ncm.app.dto.station.CurrentStation;
import com.ncm.app.dto.station.ListedStationResponse;
import com.ncm.app.dto.station.StationDetailsResponse;
import com.ncm.app.dto.station.StationKind;
import com.ncm.app.dto.station.StationLocationResponse;
import com.ncm.app.dto.station.StationResponse;
import com.ncm.app.dto.station.StationSearchRequest;
import com.ncm.app.model.license.LicenseType;
import com.ncm.app.model.station.ListedStation;
import com.ncm.app.model.station.Station;
import com.ncm.app.model.station.StationListFilter;
import com.ncm.app.util.Callsigns;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.Named;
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

  @Mapping(target = "latitude", source = "station.latLong.y")
  @Mapping(target = "longitude", source = "station.latLong.x")
  @Mapping(target = "isLocationTyped", source = "station.locationTyped")
  StationLocationResponse toLocation(Station station, String mapTileUrl);

  ListedStationResponse toListedStation(ListedStation station);

  @Mapping(target = "partOfCallsign", source = "text", qualifiedByName = "normalizeCallsign")
  @Mapping(target = "partOfName", source = "text")
  StationListFilter toFilter(StationSearchRequest request);

  @Named("normalizeCallsign")
  static String normalizeCallsign(String text) {
    return Callsigns.normalize(text);
  }

  @ValueMapping(source = "AMATEUR", target = "HAM")
  StationKind toKind(LicenseType licenseType);

  @Mapping(target = "stationId", source = "id")
  @Mapping(target = "temporaryStationId", ignore = true)
  CurrentStation toCurrentStation(Station station);
}
