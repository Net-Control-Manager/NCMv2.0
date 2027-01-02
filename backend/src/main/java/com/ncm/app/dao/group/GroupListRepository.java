package com.ncm.app.dao.group;

import com.ncm.app.model.group.GroupListFilter;
import com.ncm.app.model.group.ListedGroup;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** All Groups in one list, for Admins (spec A3.7 AC1). */
@Repository
@RequiredArgsConstructor
public class GroupListRepository {

  /**
   * A manager is found by what Admins see of them, so never with a deleted account. All parts are
   * joined as whole tables and not row by row, which is about ten times faster with 5,000 Groups.
   */
  private static final String MATCHING =
      """
      FROM (
        SELECT grp.id, grp.name, grp.callsign, group_type.name AS group_type, grp.date_added,
          grp.is_deleted, coalesce(active.manager_count, 0) AS active_manager_count
        FROM ncm_group grp
        JOIN group_type ON group_type.id = grp.group_type_id
        LEFT JOIN (
          SELECT manager.group_id, count(*) AS manager_count
          FROM group_manager manager JOIN user_account ON user_account.id = manager.user_id
          WHERE NOT user_account.is_suspended AND NOT user_account.is_deleted
          GROUP BY manager.group_id
        ) active ON active.group_id = grp.id
      ) listed
      WHERE (strpos(lower(name), lower(:text)) > 0
          OR strpos(upper(callsign), :partOfCallsign) > 0
          OR id IN (
            SELECT manager.group_id
            FROM group_manager manager
            JOIN (
              SELECT id, email, ham_station_id AS station_id FROM user_account WHERE NOT is_deleted
              UNION ALL
              SELECT id, email, gmrs_station_id FROM user_account WHERE NOT is_deleted
            ) account ON account.id = manager.user_id
            LEFT JOIN station ON station.id = account.station_id
            WHERE strpos(account.email, :partOfEmail) > 0
              OR strpos(station.callsign, :partOfCallsign) > 0
              OR strpos(
                lower(concat_ws(
                  ' ',
                  coalesce(station.changed_first_name, station.first_name),
                  coalesce(station.changed_last_name, station.last_name),
                  station.first_name,
                  station.last_name)),
                lower(:text)) > 0))
        AND (:groupType::text IS NULL OR lower(group_type) = lower(:groupType))
        AND (:isDeleted::boolean IS NULL OR is_deleted = :isDeleted)
        AND (:isWithoutActiveManager::boolean IS NULL
          OR (active_manager_count = 0) = :isWithoutActiveManager)
      """;

  private final JdbcClient jdbcClient;

  /**
   * @param pageable sorted only by columns of this query
   */
  public Page<ListedGroup> search(GroupListFilter filter, Pageable pageable) {
    String page = " ORDER BY " + orderOf(pageable.getSort()) + " LIMIT :limit OFFSET :offset";
    return new PageImpl<>(
        matching("SELECT listed.* ", page, filter)
            .param("limit", pageable.getPageSize())
            .param("offset", pageable.getOffset())
            .query(ListedGroup.class)
            .list(),
        pageable,
        matching("SELECT count(*) ", "", filter).query(Long.class).single());
  }

  /**
   * The names that the Group Types of all Groups have, each once, ignoring capitals. Sorted by
   * name. Only the ones that the most Groups have, because Users can type any number of them.
   */
  public List<String> findUsedGroupTypes(int limit) {
    return jdbcClient
        .sql(
            """
            SELECT name FROM (
              SELECT min(group_type.name) AS name
              FROM ncm_group grp JOIN group_type ON group_type.id = grp.group_type_id
              GROUP BY lower(group_type.name)
              ORDER BY count(*) DESC, lower(group_type.name)
              LIMIT :limit
            ) used
            ORDER BY lower(name)
            """)
        .param("limit", limit)
        .query(String.class)
        .list();
  }

  private JdbcClient.StatementSpec matching(String select, String page, GroupListFilter filter) {
    return jdbcClient
        .sql(select + MATCHING + page)
        .param("text", filter.text())
        .param("partOfCallsign", filter.partOfCallsign())
        .param("partOfEmail", filter.partOfEmail())
        .param("groupType", filter.groupType())
        .param("isDeleted", filter.isDeleted())
        .param("isWithoutActiveManager", filter.isWithoutActiveManager());
  }

  private static String orderOf(Sort sort) {
    return sort.stream()
        .map(order -> order.getProperty() + " " + order.getDirection())
        .collect(Collectors.joining(", "));
  }
}
