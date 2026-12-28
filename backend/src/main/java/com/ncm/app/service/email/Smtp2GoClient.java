package com.ncm.app.service.email;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ncm.app.dto.SecretValue;
import com.ncm.app.dto.email.EmailAttachment;
import com.ncm.app.dto.email.EmailDetails;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

/** Sends one email through SMTP2Go's HTTP API (https://developers.smtp2go.com). */
@Component
@RequiredArgsConstructor
class Smtp2GoClient {

  private static final String API_KEY_HEADER = "X-Smtp2go-Api-Key";
  private static final String REPLY_TO_HEADER = "Reply-To";
  private static final int MAX_REASON_LENGTH = 1000;

  private final RestClient smtp2GoRestClient;

  /** Returns SMTP2Go's email ID, or throws {@link EmailRefusedException}. */
  String send(SecretValue apiKey, OutgoingEmail email) {
    try {
      SendReply reply =
          smtp2GoRestClient
              .post()
              .uri("/email/send")
              .header(API_KEY_HEADER, apiKey.value())
              .body(toPayload(email))
              .retrieve()
              .body(SendReply.class);
      return requireAccepted(email, reply);
    } catch (RestClientResponseException exception) {
      throw refused(
          reason(
              email,
              "HTTP " + exception.getStatusCode().value(),
              exception.getResponseBodyAsString()));
    } catch (IllegalArgumentException exception) {
      // Its message quotes the API key, so nothing of it is kept.
      throw refused("The SMTP2Go API key contains characters that can't be sent. Enter it again.");
    } catch (RestClientException exception) {
      throw refused(
          "No usable response ("
              + exception.getClass().getSimpleName()
              + "). The email may have been sent.");
    }
  }

  /** SMTP2Go answers 200 even when it refused recipients, so the counts must be checked. */
  private static String requireAccepted(OutgoingEmail email, SendReply reply) {
    if (reply == null || reply.data() == null) {
      throw refused("Empty response. The email may have been sent.");
    }
    SendResult result = reply.data();
    if (result.failed() != null && result.failed() > 0) {
      throw refused(
          reason(
              email,
              "%d recipients accepted, %d refused".formatted(result.succeeded(), result.failed()),
              String.valueOf(result.failures())));
    }
    if (result.emailId() == null) {
      throw refused("Response without an email ID. The email may have been sent.");
    }
    return result.emailId();
  }

  /**
   * SMTP2Go's own text can quote the email. It is left out if the email carries a code or link, not
   * searched for it, because a quote can come back encoded (A1.3 AC18).
   */
  private static String reason(OutgoingEmail email, String summary, String providerText) {
    return email.hasHiddenValues() ? summary : summary + ": " + providerText;
  }

  private static EmailRefusedException refused(String reason) {
    return new EmailRefusedException(
        reason.substring(0, Math.min(reason.length(), MAX_REASON_LENGTH)));
  }

  private static SendPayload toPayload(OutgoingEmail email) {
    EmailDetails details = email.details();
    return new SendPayload(
        email.sender(),
        details.to(),
        details.cc(),
        details.bcc(),
        email.body().subject(),
        email.body().htmlBody(),
        email.body().textBody(),
        replyToHeader(details.replyTo()),
        details.attachments().stream().map(Smtp2GoClient::toAttachment).toList());
  }

  private static List<Header> replyToHeader(String replyTo) {
    return replyTo == null ? List.of() : List.of(new Header(REPLY_TO_HEADER, replyTo));
  }

  private static Attachment toAttachment(EmailAttachment attachment) {
    return new Attachment(attachment.fileName(), attachment.contentType(), attachment.content());
  }

  @JsonInclude(JsonInclude.Include.NON_EMPTY)
  private record SendPayload(
      String sender,
      List<String> to,
      List<String> cc,
      List<String> bcc,
      String subject,
      @JsonProperty("html_body") String htmlBody,
      @JsonProperty("text_body") String textBody,
      @JsonProperty("custom_headers") List<Header> customHeaders,
      List<Attachment> attachments) {

    /** Masked, because Spring writes the request body to its debug log. */
    @Override
    public String toString() {
      return "SendPayload[****]";
    }
  }

  private record Header(String header, String value) {}

  /** Jackson writes {@code fileblob} as base64, which is what SMTP2Go expects. */
  private record Attachment(String filename, String mimetype, byte[] fileblob) {}

  private record SendReply(SendResult data) {}

  private record SendResult(
      @JsonProperty("email_id") String emailId,
      Integer succeeded,
      Integer failed,
      JsonNode failures) {}
}
