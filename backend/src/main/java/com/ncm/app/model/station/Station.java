package com.ncm.app.model.station;

import com.ncm.app.model.license.License;
import com.ncm.app.model.license.LicenseType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.locationtech.jts.geom.Point;

/** The holder of an FCC license, who can take part in nets (spec A2.4 §3.1). */
@Entity
@Table(name = "station")
@Getter
public class Station {

  /** The FCC only gives licenses to addresses in the US and its territories. */
  private static final String COUNTRY = "US";

  /** The FCC ID of the license. */
  @Id private Long id;

  private String callsign;

  @Enumerated(EnumType.STRING)
  private LicenseType licenseType;

  /** For a club, its whole name. */
  private String firstName;

  private String lastName;

  /** Null if the address couldn't be found. */
  @JdbcTypeCode(SqlTypes.GEOGRAPHY)
  private Point latLong;

  private String city;
  private String county;
  private String district;
  private String state;
  private String zip;
  private String country;
  private String gridSquare;
  private String what3words;
  private String email;
  private String phoneNumber;
  private String credentials;
  private Instant dateCreated;
  private boolean isDeactivated;

  /** The license's {@link License#detailsHash} when it was last copied. */
  private String licenseHash;

  /** The license's {@link License#addressHash} when it was last copied. */
  private String addressHash;

  /** Null until it is saved. That tells a new Station from a stored one, which also has an id. */
  @Version private Long version;

  protected Station() {}

  /** Has no location yet. */
  public Station(License license) {
    this.id = license.fccId();
    this.callsign = license.callsign();
    this.licenseType = license.type();
    this.country = COUNTRY;
    this.dateCreated = Instant.now();
    copyDetails(license);
  }

  private void copyDetails(License license) {
    this.firstName = license.isOfClub() ? license.entityName() : license.firstName();
    this.lastName = license.lastName();
    this.city = license.city();
    this.state = license.state();
    this.zip = license.zip();
    this.licenseHash = license.detailsHash();
    this.addressHash = license.addressHash();
  }
}
