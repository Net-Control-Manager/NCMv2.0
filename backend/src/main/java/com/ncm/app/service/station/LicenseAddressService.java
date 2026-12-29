package com.ncm.app.service.station;

import com.ncm.app.dto.location.GeocodingResult;
import com.ncm.app.model.license.License;
import com.ncm.app.service.geocoding.GeocodingService;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** Looks up where the address of a license is. Never in a transaction (decision 0003). */
@Service
@RequiredArgsConstructor
class LicenseAddressService {

  private static final int ZIP_LENGTH = 5;

  private final GeocodingService geocodingService;

  /** Only for a license with a street: a PO box has no location. */
  GeocodingResult findLocation(License license) {
    String stateAndZip = join(" ", license.state(), shortZip(license.zip()));
    return geocodingService.convertAddress(
        join(", ", license.street(), license.city(), stateAndZip));
  }

  /** The FCC writes ZIP+4 without a hyphen, such as 640630001. */
  private static String shortZip(String zip) {
    return zip == null || zip.length() <= ZIP_LENGTH ? zip : zip.substring(0, ZIP_LENGTH);
  }

  private static String join(String separator, String... parts) {
    return Stream.of(parts).filter(StringUtils::hasText).collect(Collectors.joining(separator));
  }
}
