package com.ncm.app.service.net;

import com.ncm.app.dto.net.NamedEntryResponse;
import com.ncm.app.dto.net.NetTemplateFrequencyResponse;
import com.ncm.app.dto.net.NetTemplateResponse;
import com.ncm.app.model.DefaultOrCustomEntry;
import com.ncm.app.model.net.Band;
import com.ncm.app.model.net.BandFrequency;
import com.ncm.app.model.net.NetTemplate;
import com.ncm.app.model.net.NetType;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface NetTemplateMapper {

  /**
   * @param bands every Band that the Net Template uses, by its ID
   */
  @Mapping(target = "id", source = "template.id")
  @Mapping(target = "name", source = "template.name")
  @Mapping(target = "version", source = "template.version")
  @Mapping(target = "netType", source = "netType")
  @Mapping(target = "bands", source = "template.bandIds")
  NetTemplateResponse toResponse(
      NetTemplate template, NetType netType, @Context Map<UUID, Band> bands);

  @Mapping(target = "band", source = "bandId")
  NetTemplateFrequencyResponse toFrequency(BandFrequency frequency, @Context Map<UUID, Band> bands);

  List<NamedEntryResponse> toBands(List<UUID> bandIds, @Context Map<UUID, Band> bands);

  default NamedEntryResponse toBand(UUID bandId, @Context Map<UUID, Band> bands) {
    return toNamedEntry(bands.get(bandId));
  }

  @Mapping(target = "isRemoved", source = "deleted")
  NamedEntryResponse toNamedEntry(DefaultOrCustomEntry entry);
}
