package com.ncm.app.util;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;

/** Makes and checks points on the earth, in degrees. */
public final class Coordinates {

  private static final int WGS_84 = 4326;
  private static final GeometryFactory POINTS = new GeometryFactory(new PrecisionModel(), WGS_84);

  private Coordinates() {}

  /** A point holds the longitude as x and the latitude as y, so always create it here. */
  public static Point toPoint(double latitude, double longitude) {
    return POINTS.createPoint(new Coordinate(longitude, latitude));
  }

  public static boolean areInRange(Point point) {
    return Math.abs(point.getY()) <= 90 && Math.abs(point.getX()) <= 180;
  }
}
