package com.ncm.app.dao;

import com.ncm.app.model.DashboardCounts;
import java.sql.Timestamp;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Counts for the admin dashboard (spec A2.7 AC19). Never reads the tables of FCC licenses: counting
 * 800,000 rows takes too long for a page.
 */
@Repository
@RequiredArgsConstructor
public class DashboardRepository {

  private final JdbcClient jdbcClient;

  /**
   * @param since what is newer than this is new
   * @param temporaryCreatedUntil temporary Stations created until then have ended, also if they
   *     aren't marked yet
   */
  public DashboardCounts count(Instant since, Instant temporaryCreatedUntil) {
    return jdbcClient
        .sql(
            """
            WITH active_temporary AS (
              SELECT id, created_at FROM temporary_station
              WHERE NOT is_deleted AND created_at > :temporaryCreatedUntil
            ), active_station AS (
              SELECT date_created AS created_at, lat_long IS NULL AS is_location_missing
              FROM station WHERE NOT is_deactivated
              UNION ALL
              SELECT created_at, false FROM active_temporary
            ), sign_in AS (
              SELECT token.created_at FROM station_token token
                LEFT JOIN active_temporary temporary ON temporary.id = token.temporary_station_id
              WHERE token.station_id IS NOT NULL OR temporary.id IS NOT NULL
            ), recent_email AS (
              SELECT status FROM email_log WHERE created_at >= :since
            )
            SELECT * FROM
              (SELECT count(*) AS users, count(*) FILTER (WHERE created_at >= :since) AS new_users
                FROM user_account WHERE NOT is_deleted) AS users,
              (SELECT count(*) AS active_stations,
                  count(*) FILTER (WHERE created_at >= :since) AS new_active_stations,
                  count(*) FILTER (WHERE is_location_missing) AS stations_without_location
                FROM active_station) AS stations,
              (SELECT count(*) AS station_sign_ins,
                  count(*) FILTER (WHERE created_at >= :since) AS new_station_sign_ins
                FROM sign_in) AS sign_ins,
              (SELECT count(*) FILTER (WHERE status = 'SENT') AS emails_sent,
                  count(*) FILTER (WHERE status = 'FAILED') AS emails_failed
                FROM recent_email) AS emails,
              (SELECT count(*) AS open_errors FROM system_error WHERE solved_at IS NULL) AS errors
            """)
        .param("since", Timestamp.from(since))
        .param("temporaryCreatedUntil", Timestamp.from(temporaryCreatedUntil))
        .query(DashboardCounts.class)
        .single();
  }
}
