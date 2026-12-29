package com.ncm.app.dto;

import com.ncm.app.util.validators.PhoneNumberValidator;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** For a phone number in a request (spec A2.4 AC3, AC4). A missing number is allowed. */
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ValidPhoneNumber.Check.class)
public @interface ValidPhoneNumber {

  String message() default
      "Enter a valid phone number. Outside the US, start with + and the country code.";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};

  /** Connects the annotation to the format check. */
  class Check implements ConstraintValidator<ValidPhoneNumber, String> {

    @Override
    public boolean isValid(String phoneNumber, ConstraintValidatorContext context) {
      return phoneNumber == null || PhoneNumberValidator.isValid(phoneNumber);
    }
  }
}
