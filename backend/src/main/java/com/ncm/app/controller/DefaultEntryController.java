package com.ncm.app.controller;

import com.ncm.app.dto.DefaultEntryKind;
import com.ncm.app.dto.DefaultEntryRequest;
import com.ncm.app.dto.DefaultEntryResponse;
import com.ncm.app.service.DefaultEntryManagementService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * The default Group Types, Net Types and Bands, for Admins (spec A3.7 AC5). What a User can choose
 * is in {@link GroupTypeController}, {@link NetTypeController} and {@link BandController}.
 */
@RestController
@RequestMapping("/api/v1/admin/default-entries")
@RequiredArgsConstructor
class DefaultEntryController {

  private final DefaultEntryManagementService defaultEntryManagementService;

  /** A short list, so all at once, in the order in which Users see them. */
  @GetMapping
  List<DefaultEntryResponse> getDefaultEntries(@RequestParam DefaultEntryKind kind) {
    return defaultEntryManagementService.findEntries(kind);
  }

  /** Puts it at the end. */
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  DefaultEntryResponse addDefaultEntry(
      @RequestParam DefaultEntryKind kind, @Valid @RequestBody DefaultEntryRequest request) {
    return defaultEntryManagementService.addEntry(kind, request);
  }

  @PutMapping("/{entryId}")
  DefaultEntryResponse renameDefaultEntry(
      @RequestParam DefaultEntryKind kind,
      @PathVariable UUID entryId,
      @RequestParam long version,
      @Valid @RequestBody DefaultEntryRequest request) {
    return defaultEntryManagementService.renameEntry(kind, entryId, version, request);
  }

  @DeleteMapping("/{entryId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void removeDefaultEntry(
      @RequestParam DefaultEntryKind kind, @PathVariable UUID entryId, @RequestParam long version) {
    defaultEntryManagementService.removeEntry(kind, entryId, version);
  }
}
