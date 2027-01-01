package com.ncm.app.controller;

import com.ncm.app.service.group.GroupLogoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.IOException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * The picture of a Group (spec A3.2 AC7). nginx allows larger files on this path than elsewhere.
 */
@RestController
@RequestMapping("/api/v1/groups/{groupId}/logo")
@RequiredArgsConstructor
class GroupLogoController {

  private final GroupLogoService groupLogoService;

  @GetMapping(produces = MediaType.IMAGE_PNG_VALUE)
  byte[] getGroupLogo(@PathVariable UUID groupId) {
    return groupLogoService.getLogo(groupId);
  }

  /** The body is the file itself. It isn't read before the service has checked who is calling. */
  @Operation(
      requestBody =
          @io.swagger.v3.oas.annotations.parameters.RequestBody(
              required = true,
              content =
                  @Content(
                      mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE,
                      schema = @Schema(type = "string", format = "binary"))))
  @PutMapping(consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void changeGroupLogo(@PathVariable UUID groupId, @RequestBody InputStreamResource file)
      throws IOException {
    groupLogoService.changeLogo(groupId, file.getInputStream());
  }
}
