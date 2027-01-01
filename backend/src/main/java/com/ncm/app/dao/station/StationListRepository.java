package com.ncm.app.dao.station;

import com.ncm.app.model.station.ListedStation;
import com.ncm.app.model.station.StationListFilter;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Licensed and temporary Stations in one list, for Admins (spec A2.7 AC14). */
@Repository
@RequiredArgsConstructor
public class StationListRepository {

  private static final String MATCHING =
      """
      FROM (
        SELECT station.id::text AS id, station.callsign,
          CASE station.license_type WHEN 'AMATEUR' THEN 'HAM' ELSE 'GMRS' END AS kind,
          coalesce(station.changed_first_name, station.first_name) AS first_name,
          coalesce(station.changed_last_name, station.last_name) AS last_name,
          station.first_name AS license_first_name, station.last_name AS license_last_name,
          CASE WHEN station.replaced_by_station_id IS NOT NULL THEN 'REPLACED'
            WHEN station.is_deactivated THEN 'DEACTIVATED' ELSE 'ACTIVE' END AS status,
          station.lat_long IS NULL AS is_location_missing,
          EXISTS (
            SELECT 1 FROM user_account
            WHERE station.id IN (ham_station_id, gmrs_station_id)) AS is_claimed,
          station.version
        FROM station
        UNION ALL
        SELECT id::text, callsign, 'TEMPORARY', NULL, NULL, NULL, NULL,
          CASE WHEN is_deleted OR created_at <= :createdUntil
            THEN 'DEACTIVATED' ELSE 'ACTIVE' END,
          true, false, 0
        FROM temporary_station
      ) listed
      WHERE (strpos(callsign, :partOfCallsign) > 0
          OR strpos(
            lower(concat_ws(' ', first_name, last_name, license_first_name, license_last_name)),
            lower(:partOfName)) > 0)
        AND (:kind::text IS NULL OR kind = :kind)
        AND (:status::text IS NULL OR status = :status)
        AND (:isLocationMissing::boolean IS NULL OR is_location_missing = :isLocationMissing)
      """;

  private final JdbcClient jdbcClient;

  /**
   * @param createdUntil temporary Stations created until then have ended, also if they aren't
   *     marked yet
   * @param pageable sorted only by columns of this query
   */
  public Page<ListedStation> search(
      StationListFilter filter, Instant createdUntil, Pageable pageable) {
    String page = " ORDER BY " + orderOf(pageable.getSort()) + " LIMIT :limit OFFSET :offset";
    return new PageImpl<>(
        matching("SELECT listed.* ", page, filter, createdUntil)
            .param("limit", pageable.getPageSize())
            .param("offset", pageable.getOffset())
            .query(ListedStation.class)
            .list(),
        pageable,
        matching("SELECT count(*) ", "", filter, createdUntil).query(Long.class).single());
  }

  private JdbcClient.StatementSpec matching(
      String select, String page, StationListFilter filter, Instant createdUntil) {
    return jdbcClient
        .sql(select + MATCHING + page)
        .param("createdUntil", Timestamp.from(createdUntil))
        .param("partOfCallsign", filter.partOfCallsign())
        .param("partOfName", filter.partOfName())
        .param("kind", filter.kind())
        .param("status", filter.status())
        .param("isLocationMissing", filter.isLocationMissing());
  }

  private static String orderOf(Sort sort) {
    return sort.stream()
        .map(order -> order.getProperty() + " " + order.getDirection())
        .collect(Collectors.joining(", "));
  }
}
