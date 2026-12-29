package com.ncm.app.dto.location;

/** The forms of a location that NCM converts into each other (spec A2.4 §3.3). */
public enum LocationForm {
  COORDINATES,
  STREET_ADDRESS,
  CROSS_STREET,
  WHAT3WORDS,
  GRID_SQUARE
}
