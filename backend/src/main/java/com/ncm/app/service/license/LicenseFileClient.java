package com.ncm.app.service.license;

import com.ncm.app.model.license.LicenseType;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Downloads the FCC's weekly license files (spec A2.3 §5). */
@Component
@RequiredArgsConstructor
class LicenseFileClient {

  /** 500 MB. The larger file had 193 MB in December 2026. */
  private static final long MOST_BYTES = 500L * 1024 * 1024;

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
    // Closing the answer here also stops a download that is too large.
    try (InputStream content = response.getBody();
        OutputStream file = Files.newOutputStream(target)) {
      return requireAllowedSize(StreamUtils.copyRange(content, file, 0, MOST_BYTES));
    }
  }

  /** The copy stops one byte after the limit. */
  private static long requireAllowedSize(long bytes) {
    if (bytes > MOST_BYTES) {
      throw new LicenseFileRefusedException("The file is larger than 500 MB.");
    }
    return bytes;
  }
}
