package com.ncm.app.dto;

import com.ncm.app.util.validators.PlainTextValidator;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** For free text of any number of lines. A missing text is allowed. */
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PlainText.Check.class)
public @interface PlainText {

  String message() default "must not contain control characters";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};

  /** Connects the annotation to the format check. */
  class Check implements ConstraintValidator<PlainText, String> {

    @Override
    public boolean isValid(String text, ConstraintValidatorContext context) {
      return text == null || PlainTextValidator.isText(text);
    }
  }
}
