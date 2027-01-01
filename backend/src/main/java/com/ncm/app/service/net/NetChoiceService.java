package com.ncm.app.service.net;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.DefaultOrCustomEntryRepository;
import com.ncm.app.dao.net.BandRepository;
import com.ncm.app.dao.net.NetTypeRepository;
import com.ncm.app.dto.net.ChosenOrTypedRequest;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.model.DefaultOrCustomEntry;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Finds the Bands and Net Types that a User chose or typed for a Net Template (spec A3.4 AC4, AC9).
 * Doesn't check who is calling: the services that use it do.
 */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
class NetChoiceService {

  private static final int MAX_CUSTOM_ENTRIES = 200;

  /**
   * New ones are saved in the same order by every request. Otherwise two at the same time could
   * wait for each other.
   */
  private static final Comparator<ChosenOrTypedRequest> SAVING_ORDER =
      Comparator.comparing(
          choice -> choice.name() == null ? "" : choice.name().strip(),
          String.CASE_INSENSITIVE_ORDER);

  private final NetTypeRepository netTypeRepository;
  private final BandRepository bandRepository;

  /**
   * @param present what the Net Template already has, which can stay also if nobody can choose it
   *     any more
   */
  UUID findNetType(ActingManager manager, ChosenOrTypedRequest choice, Set<UUID> present) {
    Set<UUID> choosable =
        withPresent(
            netTypeRepository.findActiveForGroup(manager.groupId(), manager.user().id()), present);
    if (choice.id() != null && !choosable.contains(choice.id())) {
      throw new BusinessRuleException(
          "NET_TYPE_UNKNOWN", "This Net Type can't be chosen any more. Choose another one.");
    }
    return findOrAdd(netTypeRepository, manager.user(), choice);
  }

  /** Like {@link #findNetType}, for several Bands at once. */
  Map<ChosenOrTypedRequest, UUID> findBands(
      ActingManager manager, Collection<ChosenOrTypedRequest> choices, Set<UUID> present) {
    Set<UUID> choosable =
        withPresent(
            bandRepository.findActiveForGroup(manager.groupId(), manager.user().id()), present);
    if (choices.stream()
        .anyMatch(choice -> choice.id() != null && !choosable.contains(choice.id()))) {
      throw BandService.bandUnknown();
    }
    Map<ChosenOrTypedRequest, UUID> bandIds = new HashMap<>();
    choices.stream()
        .distinct()
        .sorted(SAVING_ORDER)
        .forEach(choice -> bandIds.put(choice, findOrAdd(bandRepository, manager.user(), choice)));
    return bandIds;
  }

  private static Set<UUID> withPresent(
      List<? extends DefaultOrCustomEntry> choosable, Set<UUID> present) {
    return Stream.concat(choosable.stream().map(DefaultOrCustomEntry::getId), present.stream())
        .collect(Collectors.toSet());
  }

  /** AC4: a typed name that the User can't choose yet is saved for them. */
  private static <T extends DefaultOrCustomEntry> UUID findOrAdd(
      DefaultOrCustomEntryRepository<T> repository, AccountName user, ChosenOrTypedRequest choice) {
    if (choice.id() != null) {
      return choice.id();
    }
    String name = choice.name().strip();
    if (repository.findActiveByName(user.id(), name).isEmpty()
        && repository.countByOwnerId(user.id()) >= MAX_CUSTOM_ENTRIES) {
      throw new BusinessRuleException(
          "TOO_MANY_CUSTOM_ENTRIES",
          "You have %d names of your own here, and that is the most. Choose one from the list."
              .formatted(MAX_CUSTOM_ENTRIES));
    }
    return repository.findOrAddByName(user.id(), name).getId();
  }
}
