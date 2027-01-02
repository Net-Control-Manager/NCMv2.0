package com.ncm.app.dto;

import com.ncm.app.util.validators.PlainTextValidator;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/**
 * A Group Type, Net Type or Band, either chosen from the known ones or typed (spec A3.4 AC4, AC9).
 *
 * @param id of one that the User can choose, or that is used already. So an entry that an Admin
 *     renames meanwhile stays the same one (spec A3.7 AC5)
 * @param name what the User typed. Saved for this User if they can't choose one with this name yet
 */
public record ChosenOrTypedRequest(UUID id, @Size(max = 50) String name) {

  @Schema(hidden = true)
  @AssertTrue(message = "must have either an id, or a name of one line")
  public boolean isEitherChosenOrTyped() {
    return id == null ? PlainTextValidator.isLine(name) : name == null;
  }
}
