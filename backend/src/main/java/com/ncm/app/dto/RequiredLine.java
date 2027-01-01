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

/** For one line of free text that must be there. */
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = RequiredLine.Check.class)
public @interface RequiredLine {

  String message() default "must be one line of text and not empty";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};

  /** Connects the annotation to the format check. */
  class Check implements ConstraintValidator<RequiredLine, String> {

    @Override
    public boolean isValid(String text, ConstraintValidatorContext context) {
      return PlainTextValidator.isLine(text);
    }
  }
}
