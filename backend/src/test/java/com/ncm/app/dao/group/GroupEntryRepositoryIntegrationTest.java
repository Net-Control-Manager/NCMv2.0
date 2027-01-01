package com.ncm.app.dao.group;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ncm.IntegrationTest;
import com.ncm.TestGroups;
import com.ncm.TestUsers;
import com.ncm.app.dao.net.NetTemplateRepository;
import com.ncm.app.dao.net.RollCallRepository;
import com.ncm.app.model.group.GroupClosing;
import com.ncm.app.model.group.GroupEntry;
import com.ncm.app.model.group.GroupPreamble;
import com.ncm.app.model.net.BandFrequency;
import com.ncm.app.model.net.NetTemplate;
import com.ncm.app.model.net.RollCall;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/** What a Group saves for its nets, and what the database itself refuses (spec A3.1). */
class GroupEntryRepositoryIntegrationTest extends IntegrationTest {

  private final GroupPreambleRepository groupPreambleRepository;
  private final GroupClosingRepository groupClosingRepository;
  private final RollCallRepository rollCallRepository;
  private final NetTemplateRepository netTemplateRepository;
  private final TestGroups testGroups;
  private final TestUsers testUsers;
  private final JdbcTemplate jdbcTemplate;
  private final TransactionTemplate transactionTemplate;
  private UUID groupId;
  private UUID userId;

  @Autowired
  GroupEntryRepositoryIntegrationTest(
      GroupPreambleRepository groupPreambleRepository,
      GroupClosingRepository groupClosingRepository,
      RollCallRepository rollCallRepository,
      NetTemplateRepository netTemplateRepository,
      TestGroups testGroups,
      TestUsers testUsers,
      JdbcTemplate jdbcTemplate,
      TransactionTemplate transactionTemplate) {
    this.groupPreambleRepository = groupPreambleRepository;
    this.groupClosingRepository = groupClosingRepository;
    this.rollCallRepository = rollCallRepository;
    this.netTemplateRepository = netTemplateRepository;
    this.testGroups = testGroups;
    this.testUsers = testUsers;
    this.jdbcTemplate = jdbcTemplate;
    this.transactionTemplate = transactionTemplate;
  }

  @BeforeEach
  void addGroup() {
    groupId = testGroups.add("Test Club");
    userId = testUsers.add(UUID.randomUUID() + "@example.com", "password-for-tests").id();
  }

  @AfterEach
  void deleteGroups() {
    testGroups.deleteAll();
  }

  @Test
  void AC3_callsignsKeepTheirOrderAlsoAfterAChange() {
    UUID id = addRollCall(groupId, "W1C", "W1A", "W1B").getId();
    assertCallsigns(id, "W1C", "W1A", "W1B");

    changeRollCall(id, Collections::reverse);
    assertCallsigns(id, "W1B", "W1A", "W1C");

    changeRollCall(id, callsigns -> callsigns.remove("W1B"));
    assertCallsigns(id, "W1A", "W1C");
  }

  @Test
  void AC3_bandsAndFrequenciesOfANetTemplateKeepTheirOrderAlsoAfterAChange() {
    UUID band2m = testGroups.defaultId("band", "2m");
    UUID band80m = testGroups.defaultId("band", "80m");
    BandFrequency first = new BandFrequency(band80m, "3.900 MHz", "3.905 MHz");
    BandFrequency second = new BandFrequency(band2m, "146.520 MHz", null);
    NetTemplate template = newTemplate(groupId);
    template.getBandIds().addAll(List.of(band80m, band2m));
    template.getFrequencies().addAll(List.of(first, second));
    UUID id = netTemplateRepository.save(template).getId();
    assertBandsAndFrequencies(id, List.of(band80m, band2m), List.of(first, second));

    transactionTemplate.executeWithoutResult(transaction -> {
      NetTemplate saved = netTemplateRepository.findById(id).orElseThrow();
      Collections.reverse(saved.getBandIds());
      Collections.reverse(saved.getFrequencies());
    });

    assertBandsAndFrequencies(id, List.of(band2m, band80m), List.of(second, first));
  }

  @Test
  void AC3_aCallsignOrBandIsOnlyOnceInAList() {
    assertThatThrownBy(() -> addRollCall(groupId, "W1A", "W1A"))
        .hasStackTraceContaining("roll_call_callsign_roll_call_id_callsign_key");

    UUID band = testGroups.defaultId("band", "2m");
    NetTemplate template = newTemplate(groupId);
    template.getBandIds().addAll(List.of(band, band));
    assertThatThrownBy(() -> netTemplateRepository.save(template))
        .hasStackTraceContaining("net_template_band_net_template_id_band_id_key");
  }

  @Test
  void AC3_aRollCallHasAtMost200CallsignsInCapitals() {
    String[] most =
        IntStream.range(0, 200).mapToObj(number -> "W1T" + number).toArray(String[]::new);
    addRollCall(groupId, most);

    String[] tooMany = Stream.concat(Stream.of(most), Stream.of("W1A")).toArray(String[]::new);
    assertThatThrownBy(() -> addRollCall(groupId, tooMany))
        .hasStackTraceContaining("roll_call_callsign_position_check");
    assertThatThrownBy(() -> addRollCall(groupId, "w1a"))
        .hasStackTraceContaining("roll_call_callsign_callsign_check");
  }

  @ParameterizedTest
  @ValueSource(strings = {"group_preamble", "group_closing", "roll_call", "net_template"})
  void AC4_aDeletedEntryStaysButIsNotFound(String table) {
    addOneOfEach();
    assertThat(activeEntries(table, groupId)).hasSize(1);

    jdbcTemplate.update("UPDATE " + table + " SET is_deleted = true");

    assertThat(activeEntries(table, groupId)).isEmpty();
    assertThat(repositoryOf(table).findAll()).singleElement().returns(true, GroupEntry::isDeleted);
  }

  @ParameterizedTest
  @ValueSource(strings = {"group_preamble", "group_closing", "roll_call", "net_template"})
  void AC4_onlyTheEntriesOfThisGroupAreFound(String table) {
    addOneOfEach();

    assertThat(activeEntries(table, testGroups.add("Other Club"))).isEmpty();
  }

  @Test
  void activeEntriesAreSortedByNameIgnoringCapitals() {
    Stream.of("beta", "Gamma", "Alpha")
        .forEach(name -> rollCallRepository.save(new RollCall(groupId, name, List.of())));

    assertThat(rollCallRepository.findActiveOfGroup(groupId))
        .extracting(GroupEntry::getName)
        .containsExactly("Alpha", "beta", "Gamma");
  }

  @Test
  void AC1_aNetTemplateLinksOnlyToARollCallOfItsOwnGroup() {
    UUID template = netTemplateRepository.save(newTemplate(groupId)).getId();
    UUID own = addRollCall(groupId).getId();
    UUID foreign = addRollCall(testGroups.add("Other Club")).getId();

    setRollCall(template, own);
    assertThat(netTemplateRepository.findById(template))
        .map(NetTemplate::getRollCallId)
        .contains(own);
    assertThatThrownBy(() -> setRollCall(template, foreign))
        .hasMessageContaining("net_template_roll_call_fkey");
  }

  private void addOneOfEach() {
    groupPreambleRepository.save(new GroupPreamble(groupId, "Weekly", "<p>Hello</p>", userId));
    groupClosingRepository.save(new GroupClosing(groupId, "Weekly", "<p>Goodbye</p>", userId));
    addRollCall(groupId);
    netTemplateRepository.save(newTemplate(groupId));
  }

  private RollCall addRollCall(UUID group, String... callsigns) {
    return rollCallRepository.save(new RollCall(group, "Members", List.of(callsigns)));
  }

  private NetTemplate newTemplate(UUID group) {
    return new NetTemplate(
        group, "Weekly", "{group} {date}", testGroups.defaultId("net_type", "Weekly"));
  }

  private GroupEntryRepository<? extends GroupEntry> repositoryOf(String table) {
    return switch (table) {
      case "group_preamble" -> groupPreambleRepository;
      case "group_closing" -> groupClosingRepository;
      case "roll_call" -> rollCallRepository;
      default -> netTemplateRepository;
    };
  }

  private List<? extends GroupEntry> activeEntries(String table, UUID group) {
    return repositoryOf(table).findActiveOfGroup(group);
  }

  private void changeRollCall(UUID id, Consumer<List<String>> change) {
    transactionTemplate.executeWithoutResult(
        transaction -> change.accept(rollCallRepository.findById(id).orElseThrow().getCallsigns()));
  }

  private void assertCallsigns(UUID id, String... callsigns) {
    transactionTemplate.executeWithoutResult(transaction ->
        assertThat(rollCallRepository.findById(id).orElseThrow().getCallsigns())
            .containsExactly(callsigns));
  }

  private void assertBandsAndFrequencies(
      UUID id, List<UUID> bandIds, List<BandFrequency> frequencies) {
    transactionTemplate.executeWithoutResult(transaction -> {
      NetTemplate saved = netTemplateRepository.findById(id).orElseThrow();
      assertThat(saved.getBandIds()).containsExactlyElementsOf(bandIds);
      assertThat(saved.getFrequencies()).containsExactlyElementsOf(frequencies);
    });
  }

  private void setRollCall(UUID templateId, UUID rollCallId) {
    jdbcTemplate.update(
        "UPDATE net_template SET roll_call_id = ? WHERE id = ?", rollCallId, templateId);
  }
}
