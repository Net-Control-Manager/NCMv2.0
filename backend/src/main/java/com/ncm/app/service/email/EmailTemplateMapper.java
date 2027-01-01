package com.ncm.app.service.email;

import com.ncm.app.dto.email.EmailLayoutResponse;
import com.ncm.app.dto.email.EmailTemplateResponse;
import com.ncm.app.dto.email.EmailTemplateSummaryResponse;
import com.ncm.app.model.email.EmailLayout;
import com.ncm.app.model.email.EmailTemplate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface EmailTemplateMapper {

  @Mapping(target = "placeholders", source = "sampleValues")
  EmailTemplateResponse toResponse(EmailTemplate template);

  EmailTemplateSummaryResponse toSummary(EmailTemplate template);

  EmailLayoutResponse toResponse(EmailLayout layout);

  /** How an Admin writes each value in the template. */
  default List<String> toPlaceholders(Map<String, Object> sampleValues) {
    return sampleValues.entrySet().stream()
        .map(value -> toPlaceholder(value.getKey(), value.getValue()))
        .toList();
  }

  private static String toPlaceholder(String name, Object sample) {
    return switch (sample) {
      case Boolean ignored -> "{{#%s}} ... {{/%s}}".formatted(name, name);
      case List<?> entries when entries.getFirst() instanceof Map<?, ?> entry ->
          "{{#%s}} %s {{/%s}}".formatted(name, placeholdersOf(entry), name);
      default -> "{{%s}}".formatted(name);
    };
  }

  private static String placeholdersOf(Map<?, ?> entry) {
    return entry.keySet().stream().map("{{%s}}"::formatted).collect(Collectors.joining(" "));
  }
}
