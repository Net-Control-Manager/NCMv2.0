package com.ncm.app.service.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.email.EmailAttachment;
import com.ncm.app.dto.email.EmailBody;
import com.ncm.app.dto.email.EmailDetails;
import com.ncm.app.dto.email.RenderedTemplate;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseActions;
import org.springframework.web.client.RestClient;

class Smtp2GoClientTest {

  private static final SecretValue API_KEY = new SecretValue("api-test");
  private static final String ACCEPTED =
      """
      {"request_id": "r1",
       "data": {"succeeded": 1, "failed": 0, "failures": [], "email_id": "smtp2go-1"}}
      """;

  private final RestClient.Builder builder =
      RestClient.builder().baseUrl("https://smtp2go.test/v3");
  private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
  private final Smtp2GoClient client = new Smtp2GoClient(builder.build());

  @Test
  void AC12_sendsEveryFieldWithBase64Attachments() {
    expectSend(API_KEY)
        .andExpect(
            content()
                .json(
                    """
                    {"sender": "ncm@example.org",
                     "to": ["to@example.org"],
                     "cc": ["cc@example.org"],
                     "bcc": ["bcc@example.org"],
                     "subject": "Subject",
                     "html_body": "<p>Hi</p>",
                     "text_body": "Hi",
                     "custom_headers": [{"header": "Reply-To", "value": "reply@example.org"}],
                     "attachments": [
                       {"filename": "a.txt", "mimetype": "text/plain", "fileblob": "aGVsbG8="}]}
                    """,
                    JsonCompareMode.STRICT))
        .andRespond(withSuccess(ACCEPTED, MediaType.APPLICATION_JSON));
    EmailDetails details =
        new EmailDetails(
            List.of("to@example.org"),
            List.of("cc@example.org"),
            List.of("bcc@example.org"),
            null,
            "reply@example.org",
            List.of(
                new EmailAttachment(
                    "a.txt", "text/plain", "hello".getBytes(StandardCharsets.UTF_8))));

    assertThat(client.send(API_KEY, email(details, new EmailBody("Subject", "<p>Hi</p>", "Hi"))))
        .isEqualTo("smtp2go-1");
    server.verify();
  }

  @Test
  void AC12_leavesOutFieldsThatAreNotSet() {
    expectSend(API_KEY)
        .andExpect(
            content()
                .json(
                    """
                    {"sender": "ncm@example.org", "to": ["to@example.org"],
                     "subject": "Subject", "text_body": "Hi"}
                    """,
                    JsonCompareMode.STRICT))
        .andRespond(withSuccess(ACCEPTED, MediaType.APPLICATION_JSON));

    client.send(API_KEY, textEmail());

    server.verify();
  }

  @Test
  void AC14_httpErrorKeepsStatusAndProviderTextInTheReasonOnly() {
    expectSend(API_KEY)
        .andRespond(
            withStatus(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"data\": {\"error\": \"Sender not verified\"}}"));

    EmailRefusedException refused = sendRefused(client, API_KEY);

    assertThat(refused.getReason()).contains("HTTP 400").contains("Sender not verified");
    assertThat(refused).hasNoCause().hasMessageNotContaining("Sender not verified");
  }

  @Test
  void AC14_refusedRecipientInA200ResponseIsAFailure() {
    respondWith(
        """
        {"data": {"succeeded": 0, "failed": 1, "failures": ["mailbox blocked"],
                  "email_id": "smtp2go-1"}}
        """);

    assertThat(sendRefused(client, API_KEY).getReason())
        .contains("0 recipients accepted, 1 refused")
        .contains("mailbox blocked");
  }

  @Test
  void AC18_httpErrorQuotingASecretIsNotKept() {
    expectSend(API_KEY)
        .andRespond(
            withStatus(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"data\": {\"error\": \"Bad text_body: Your code is 123456\"}}"));

    assertThat(secretEmailRefused().getReason()).isEqualTo("HTTP 400");
  }

  @Test
  void AC18_refusalQuotingASecretIsNotKept() {
    respondWith(
        """
        {"data": {"succeeded": 0, "failed": 1, "failures": ["Refused: Your code is 123456"]}}
        """);

    assertThat(secretEmailRefused().getReason()).isEqualTo("0 recipients accepted, 1 refused");
  }

  @Test
  void AC14_responseWithoutResultIsAFailure() {
    respondWith("{}");

    assertThat(sendRefused(client, API_KEY).getReason()).contains("Empty response");
  }

  @Test
  void AC14_responseWithoutEmailIdIsAFailure() {
    respondWith("{\"data\": {}}");

    assertThat(sendRefused(client, API_KEY).getReason()).contains("without an email ID");
  }

  @Test
  void AC14_unreachableProviderIsAFailure() {
    assertThat(sendRefused(unreachableClient(), API_KEY).getReason())
        .contains("No usable response");
  }

  @Test
  void AC14_unusableApiKeyIsAFailureThatNeverQuotesTheKey() {
    EmailRefusedException refused =
        sendRefused(unreachableClient(), new SecretValue("api-bad\nkey"));

    assertThat(refused.getReason()).contains("Enter it again").doesNotContain("api-bad");
    assertThat(refused).hasNoCause();
  }

  private ResponseActions expectSend(SecretValue apiKey) {
    return server
        .expect(requestTo("https://smtp2go.test/v3/email/send"))
        .andExpect(method(HttpMethod.POST))
        .andExpect(header("X-Smtp2go-Api-Key", apiKey.value()));
  }

  private void respondWith(String json) {
    expectSend(API_KEY).andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
  }

  /** Uses the real HTTP client, against a port nothing listens on. */
  private static Smtp2GoClient unreachableClient() {
    return new Smtp2GoClient(
        RestClient.builder()
            .baseUrl("http://localhost:1")
            .requestFactory(new JdkClientHttpRequestFactory())
            .build());
  }

  private static EmailRefusedException sendRefused(Smtp2GoClient client, SecretValue apiKey) {
    return catchThrowableOfType(
        EmailRefusedException.class, () -> client.send(apiKey, textEmail()));
  }

  private EmailRefusedException secretEmailRefused() {
    OutgoingEmail email =
        OutgoingEmail.ofTemplate(
            "ncm@example.org",
            textEmail().details(),
            new RenderedTemplate(
                new EmailBody("Subject", null, "Your code is 123456"),
                new EmailBody("Subject", null, "Your code is [hidden]")),
            "test-code");
    return catchThrowableOfType(EmailRefusedException.class, () -> client.send(API_KEY, email));
  }

  private static OutgoingEmail textEmail() {
    EmailDetails details =
        new EmailDetails(List.of("to@example.org"), null, null, null, null, null);
    return email(details, new EmailBody("Subject", null, "Hi"));
  }

  private static OutgoingEmail email(EmailDetails details, EmailBody body) {
    return OutgoingEmail.basic("ncm@example.org", details, body);
  }
}
