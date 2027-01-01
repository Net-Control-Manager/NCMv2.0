package com.ncm;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.group.GroupManagerRepository;
import com.ncm.app.dao.group.GroupRepository;
import com.ncm.app.model.group.Group;
import com.ncm.app.model.group.GroupManager;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Adds and deletes Groups without their rules. */
@Component
@RequiredArgsConstructor
public class TestGroups {

  /** Those that refer to others come first. */
  private static final List<String> TABLES =
      List.of(
          "group_poi",
          "group_poi_type",
          "net_template_frequency",
          "net_template_band",
          "net_template",
          "roll_call_callsign",
          "roll_call",
          "group_closing",
          "group_preamble",
          "group_frequency",
          "group_logo",
          "group_manager_invitation",
          "group_manager",
          "ncm_group");

  private final GroupRepository groupRepository;
  private final GroupManagerRepository groupManagerRepository;
  private final JdbcTemplate jdbcTemplate;

  /** A club without a manager. */
  public UUID add(String name) {
    return groupRepository.save(new Group(name, defaultId("group_type", "Club"), "W1TST")).getId();
  }

  public void addManager(UUID groupId, AccountName user) {
    groupManagerRepository.save(new GroupManager(groupId, user.id(), user.id()));
  }

  public void markDeleted(UUID groupId) {
    jdbcTemplate.update("UPDATE ncm_group SET is_deleted = true WHERE id = ?", groupId);
  }

  /**
   * The ID of a default entry.
   *
   * @param table of Group Types, Net Types or Bands
   */
  public UUID defaultId(String table, String name) {
    return jdbcTemplate.queryForObject(
        "SELECT id FROM " + table + " WHERE name = ? AND is_default", UUID.class, name);
  }

  /**
   * Adds a custom entry of this User and returns its ID.
   *
   * @param table of Group Types, Net Types or Bands
   */
  public UUID addCustom(String table, String name, AccountName owner) {
    UUID id = UUID.randomUUID();
    jdbcTemplate.update(
        "INSERT INTO " + table + " (id, name, is_default, owner_id) VALUES (?, ?, false, ?)",
        id,
        name,
        owner.id());
    return id;
  }

  /** Also the Group Types, Net Types and Bands that Users typed. */
  public void deleteAll() {
    TABLES.forEach(table -> jdbcTemplate.update("DELETE FROM " + table));
    for (String table : List.of("group_type", "net_type", "band")) {
      jdbcTemplate.update("DELETE FROM " + table + " WHERE NOT is_default");
    }
  }
}
