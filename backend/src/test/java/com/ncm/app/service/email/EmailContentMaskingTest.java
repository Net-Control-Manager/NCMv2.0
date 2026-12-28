package com.ncm.app.service.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.email.EmailBody;
import com.ncm.app.dto.email.EmailDetails;
import com.ncm.app.dto.email.RenderedTemplate;
import java.util.List;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * A rendered email holds its codes and links as plain text, so none of its records may print it.
 */
@ExtendWith(OutputCaptureExtension.class)
class EmailContentMaskingTest {

  private static final String CODE = "123456";
  private static final String REST_CLIENT_LOGGER = "org.springframework.web.client";

  private final EmailBody body = new EmailBody("Code " + CODE, "<p>" + CODE + "</p>", CODE);
  private final RenderedTemplate rendered = new RenderedTemplate(body, body);
  private final OutgoingEmail email =
      OutgoingEmail.ofTemplate(
          "ncm@example.org",
          new EmailDetails(List.of("to@example.org"), null, null, null, null, null),
          rendered,
          "test-code");

  @Test
  void AC18_renderedEmailsDoNotPrintTheirContent() {
    assertThat(body).hasToString("EmailBody[****]");
    assertThat(rendered.toString()).doesNotContain(CODE);
    assertThat(email.toString()).doesNotContain(CODE);
  }

  @Test
  void AC18_springsDebugLogOfTheRequestDoesNotPrintTheContent(CapturedOutput log) {
    RestClient.Builder builder = RestClient.builder().baseUrl("https://smtp2go.test");
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    server
        .expect(requestTo("https://smtp2go.test/email/send"))
        .andExpect(content().string(Matchers.containsString(CODE)))
        .andRespond(withSuccess("{\"data\": {\"email_id\": \"1\"}}", MediaType.APPLICATION_JSON));
    LoggingSystem loggingSystem = LoggingSystem.get(getClass().getClassLoader());

    loggingSystem.setLogLevel(REST_CLIENT_LOGGER, LogLevel.DEBUG);
    try {
      new Smtp2GoClient(builder.build()).send(new SecretValue("api-test"), email);
    } finally {
      loggingSystem.setLogLevel(REST_CLIENT_LOGGER, null);
    }

    assertThat(log.getOut())
        .contains("Writing [")
        .doesNotContain(CODE)
        .doesNotContain("to@example.org");
  }
}
