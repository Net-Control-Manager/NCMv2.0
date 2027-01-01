package com.ncm.app.service;

import com.ncm.app.dto.DefaultEntryResponse;
import com.ncm.app.dto.DefaultOrCustomEntryResponse;
import com.ncm.app.model.DefaultOrCustomEntry;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/** For Group Types, Net Types and Bands, which look the same to whoever chooses one. */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface DefaultOrCustomEntryMapper {

  @Mapping(target = "isDefault", source = "default")
  DefaultOrCustomEntryResponse toResponse(DefaultOrCustomEntry entry);

  DefaultEntryResponse toDefaultEntry(DefaultOrCustomEntry entry);

  List<DefaultOrCustomEntryResponse> toResponses(List<? extends DefaultOrCustomEntry> entries);
}
