package com.ncm.app.controller;

import com.ncm.app.service.license.LicenseImportManagementService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Imports of FCC licenses, for Admins. */
@RestController
@RequestMapping("/api/v1/admin/fcc-license-imports")
@RequiredArgsConstructor
class FccLicenseImportController {

  private final LicenseImportManagementService licenseImportManagementService;

  /** The answer doesn't wait for the import, which takes minutes. */
  @PostMapping
  @ResponseStatus(HttpStatus.ACCEPTED)
  void startLicenseImport() {
    licenseImportManagementService.startImport();
  }
}
