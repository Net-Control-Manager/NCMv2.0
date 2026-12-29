package com.ncm.app.dto.location;

import static org.assertj.core.api.Assertions.assertThat;

import com.ncm.app.util.Coordinates;
import org.junit.jupiter.api.Test;

class LocationDtoTest {

  @Test
  void A24_AC12_neverShowsItsLocationAsText() {
    LocationDto location =
        new LocationDto(
            Coordinates.toPoint(39.0997, -94.5786),
            "ADDRESS",
            "CITY",
            "COUNTY",
            "STATE",
            "CROSS",
            "WORDS",
            "GRID");

    assertThat(location).hasToString("LocationDto[****]");
  }
}
