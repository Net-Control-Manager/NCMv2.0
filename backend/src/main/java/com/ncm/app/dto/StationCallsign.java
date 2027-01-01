package com.ncm.app.dto;

import com.ncm.app.util.Callsigns;
import com.ncm.app.util.validators.StationCallsignValidator;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** For the callsign of any Station, also in small letters or with spaces around it. */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = StationCallsign.Check.class)
public @interface StationCallsign {

  String message() default "must have 3 to 20 letters, digits and hyphens";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};

  /** Connects the annotation to the format check. */
  class Check implements ConstraintValidator<StationCallsign, String> {

    @Override
    public boolean isValid(String callsign, ConstraintValidatorContext context) {
      return callsign != null && StationCallsignValidator.isValid(Callsigns.normalize(callsign));
    }
  }
}
