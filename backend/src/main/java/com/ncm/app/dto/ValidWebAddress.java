package com.ncm.app.dto;

import com.ncm.app.util.validators.WebAddressValidator;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** For the address of a website. A missing or empty one is allowed. */
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ValidWebAddress.Check.class)
public @interface ValidWebAddress {

  String message() default "must start with http:// or https://";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};

  /** Connects the annotation to the format check. */
  class Check implements ConstraintValidator<ValidWebAddress, String> {

    @Override
    public boolean isValid(String text, ConstraintValidatorContext context) {
      return text == null || text.isBlank() || WebAddressValidator.isValid(text.strip());
    }
  }
}
