package com.ncm.app.dto;

import com.ncm.app.util.validators.DefaultNetNameValidator;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** For the default net name of a Net Template (spec A3.4 AC3). A missing one is allowed. */
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = DefaultNetName.Check.class)
public @interface DefaultNetName {

  /** With a backslash before each brace, or the validation would fill the variables in itself. */
  String message() default
      "may only have these variables in braces: \\{group\\}, \\{groupcall\\}, \\{type\\}, \\{date\\}, \\{freq\\}";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};

  /** Connects the annotation to the format check. */
  class Check implements ConstraintValidator<DefaultNetName, String> {

    @Override
    public boolean isValid(String text, ConstraintValidatorContext context) {
      return text == null || DefaultNetNameValidator.isValid(text);
    }
  }
}
