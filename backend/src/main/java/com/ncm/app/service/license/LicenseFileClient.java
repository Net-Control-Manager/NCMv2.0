package com.ncm.app.service.license;

import com.ncm.app.model.license.LicenseType;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Downloads the FCC's weekly license files (spec A2.3 §5). */
@Component
@RequiredArgsConstructor
class LicenseFileClient {

  private final RestClient fccLicenseRestClient;

  /** Overwrites the target. Throws {@link LicenseFileRefusedException} if anything goes wrong. */
  void download(LicenseType type, Path target) {
    try {
      fccLicenseRestClient
          .get()
          .uri(type == LicenseType.AMATEUR ? "/l_amat.zip" : "/l_gmrs.zip")
          .exchange((request, response) -> save(response, target));
    } catch (RestClientException exception) {
      throw new LicenseFileRefusedException(
          "The download failed ("
              + exception.getMostSpecificCause().getClass().getSimpleName()
              + ").");
    }
  }

  /** Only 200 brings a file: a redirect isn't followed, and is no error for the client. */
  private static long save(ClientHttpResponse response, Path target) throws IOException {
    if (response.getStatusCode().value() != HttpStatus.OK.value()) {
      throw new LicenseFileRefusedException(
          "The FCC's server answered HTTP " + response.getStatusCode().value() + ".");
    }
    return Files.copy(response.getBody(), target, StandardCopyOption.REPLACE_EXISTING);
  }
}
