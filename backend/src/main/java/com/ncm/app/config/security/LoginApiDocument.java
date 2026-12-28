package com.ncm.app.config.security;

import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import java.util.Arrays;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;

/**
 * Adds the login endpoints to the API document, so the frontend's client is generated for them too
 * (ARCHITECTURE §5.5). Spring Security's filters answer them, and springdoc only finds controllers.
 */
@Configuration
class LoginApiDocument {

  @Bean
  OpenApiCustomizer loginEndpoints() {
    return document ->
        document
            .path(PasswordLoginFilter.USER_PATH, post("logIn", passwordForm()))
            .path(PasswordLoginFilter.ADMIN_PATH, post("logInAdmin", passwordForm()))
            .path(SecondFactorFilter.PATH, post("enterSecondFactor", secondFactorForm()))
            .path(SecurityConfiguration.LOGOUT_PATH, new PathItem().post(operation("logOut")));
  }

  private static PathItem post(String operationId, Schema<?> form) {
    MediaType formBody = new MediaType().schema(form);
    Content content =
        new Content()
            .addMediaType(
                org.springframework.http.MediaType.APPLICATION_FORM_URLENCODED_VALUE, formBody);
    RequestBody requestBody = new RequestBody().required(true).content(content);
    return new PathItem().post(operation(operationId).requestBody(requestBody));
  }

  private static Operation operation(String operationId) {
    HttpStatus success = HttpStatus.NO_CONTENT;
    ApiResponses responses =
        new ApiResponses()
            .addApiResponse(
                String.valueOf(success.value()),
                new ApiResponse().description(success.getReasonPhrase()));
    return new Operation().operationId(operationId).responses(responses);
  }

  private static Schema<?> passwordForm() {
    return new ObjectSchema()
        .addProperty("email", new StringSchema())
        .addProperty("password", new StringSchema())
        .required(List.of("email", "password"));
  }

  private static Schema<?> secondFactorForm() {
    StringSchema method = new StringSchema();
    method.setEnum(Arrays.stream(SecondFactorMethod.values()).map(Enum::name).toList());
    return new ObjectSchema()
        .addProperty("method", method)
        .addProperty("code", new StringSchema())
        .required(List.of("method", "code"));
  }
}
