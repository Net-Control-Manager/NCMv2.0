package com.ncm.app.model.station;

import com.ncm.app.model.license.License;
import com.ncm.app.model.license.LicenseType;
import com.ncm.app.util.Texts;
import com.ncm.app.util.validators.GridSquareValidator;
import com.ncm.app.util.validators.What3WordsValidator;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.function.Predicate;
import lombok.Getter;
import lombok.Setter;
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

  /** What the User wants to be shown instead of the name on the license (spec A2.6 AC7). */
  private String changedFirstName;

  private String changedLastName;

  /** Null if the address couldn't be found. */
  @JdbcTypeCode(SqlTypes.GEOGRAPHY)
  private Point latLong;

  private String city;
  private String county;
  @Setter private String district;
  private String state;
  private String zip;
  private String country;
  private String gridSquare;
  private String what3words;
  @Setter private String email;
  @Setter private String phoneNumber;
  @Setter private String credentials;
  private Instant dateCreated;
  private boolean isDeactivated;

  /** The FCC's number of the licensee, the same on all of their licenses. */
  private String frn;

  /** The Station of the same licensee's newer license, if this one was replaced (spec A2.6). */
  private Long replacedByStationId;

  /** The license's {@link License#detailsHash} when it was last copied. */
  private String licenseHash;

  /** The license's {@link License#addressHash} when it was last copied. */
  private String addressHash;

  /** Whether Admins still have to be told that this new Station has no location (AC23). */
  private boolean isLocationNoticeDue;

  /** Whether an Admin typed the location, so only a new address replaces it (spec A2.7 AC16). */
  private boolean isLocationTyped;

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

  /** Any of them may be null if it isn't known. City and state always come from the license. */
  public void changeLocation(Point latLong, String county, String gridSquare, String what3words) {
    requireValid(gridSquare, GridSquareValidator::isValid);
    requireValid(what3words, What3WordsValidator::isValid);
    this.latLong = latLong;
    this.county = county;
    this.gridSquare = gridSquare;
    this.what3words = what3words;
    this.isLocationTyped = false;
  }

  /** Like {@link #changeLocation}, for a location that an Admin typed. */
  public void typeLocation(Point latLong, String county, String gridSquare, String what3words) {
    changeLocation(latLong, county, gridSquare, what3words);
    this.isLocationTyped = true;
  }

  /** Whether an Admin typed the location, and this license still has the same address. */
  public boolean keepsTypedLocation(License license) {
    return isLocationTyped && license.addressHash().equals(addressHash);
  }

  /** An empty name brings back the one on the license. */
  public void changeNames(String firstName, String lastName) {
    this.changedFirstName = Texts.stripToNull(firstName);
    this.changedLastName = Texts.stripToNull(lastName);
  }

  /** The name to show everywhere. */
  public String getShownFirstName() {
    return changedFirstName == null ? firstName : changedFirstName;
  }

  /** The name to show everywhere. */
  public String getShownLastName() {
    return changedLastName == null ? lastName : changedLastName;
  }

  public boolean hasLocation() {
    return latLong != null;
  }

  public void requestLocationNotice() {
    this.isLocationNoticeDue = true;
  }

  /** The callsign may differ from the earlier one: the FCC can change it on the same license. */
  public void activate(String callsign) {
    this.callsign = callsign;
    this.isDeactivated = false;
  }

  /** For a license that ended, or a callsign that has a new holder. */
  public void deactivate() {
    this.isDeactivated = true;
  }

  /** Everything the User entered, when they no longer have this Station (spec A2.5 AC7). */
  public void eraseUserDetails() {
    this.changedFirstName = null;
    this.changedLastName = null;
    this.district = null;
    this.email = null;
    this.phoneNumber = null;
    this.credentials = null;
  }

  /** Moves everything the User entered from the Station that this one replaces (spec A2.6 AC1). */
  public void takeUserDetailsFrom(Station replaced) {
    this.changedFirstName = replaced.changedFirstName;
    this.changedLastName = replaced.changedLastName;
    this.district = replaced.district;
    this.email = replaced.email;
    this.phoneNumber = replaced.phoneNumber;
    this.credentials = replaced.credentials;
    replaced.eraseUserDetails();
  }

  /** For good: this Station never becomes active again (spec A2.6 AC2, AC3). */
  public void replaceBy(Station newer) {
    this.replacedByStationId = newer.id;
    deactivate();
  }

  public boolean isReplaced() {
    return replacedByStationId != null;
  }

  /** Without the value, because it is a location. */
  private static void requireValid(String value, Predicate<String> isValid) {
    if (value != null && !isValid.test(value)) {
      throw new IllegalArgumentException("Not a valid form of a location");
    }
  }

  /** Everything except the callsign and the location. */
  public void copyDetails(License license) {
    this.firstName = license.isOfClub() ? license.entityName() : license.firstName();
    this.lastName = license.lastName();
    this.city = license.city();
    this.state = license.state();
    this.zip = license.zip();
    this.frn = license.frn();
    this.licenseHash = license.detailsHash();
    this.addressHash = license.addressHash();
  }
}
