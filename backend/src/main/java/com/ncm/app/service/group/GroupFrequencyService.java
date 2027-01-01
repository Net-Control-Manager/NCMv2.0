package com.ncm.app.service.group;

import com.ncm.app.config.security.AccountName;
import com.ncm.app.dao.group.GroupFrequencyRepository;
import com.ncm.app.dao.net.BandRepository;
import com.ncm.app.dto.group.GroupFrequencyRequest;
import com.ncm.app.dto.group.GroupFrequencyResponse;
import com.ncm.app.exception.BusinessRuleException;
import com.ncm.app.model.group.GroupFrequency;
import com.ncm.app.model.net.Band;
import com.ncm.app.model.net.BandFrequency;
import com.ncm.app.util.Texts;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** The frequencies of Groups. Doesn't check who is calling: the services that use it do. */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
class GroupFrequencyService {

  private final GroupFrequencyRepository groupFrequencyRepository;
  private final BandRepository bandRepository;
  private final GroupMapper groupMapper;

  /**
   * For a Group that has none yet. Keeps their order. Only Bands that this User can choose, because
   * the custom ones of others are private.
   */
  List<GroupFrequencyResponse> addFrequencies(
      UUID groupId, AccountName user, List<GroupFrequencyRequest> requests) {
    Map<UUID, String> bandNames =
        bandRepository.findActiveForUser(user.id()).stream()
            .collect(Collectors.toMap(Band::getId, Band::getName));
    List<GroupFrequencyResponse> added = new ArrayList<>();
    for (GroupFrequencyRequest request : requests) {
      String bandName =
          Optional.ofNullable(bandNames.get(request.bandId()))
              .orElseThrow(GroupFrequencyService::bandUnknown);
      GroupFrequency frequency =
          new GroupFrequency(groupId, toBandFrequency(request), added.size());
      added.add(groupMapper.toFrequency(groupFrequencyRepository.save(frequency), bandName));
    }
    return added;
  }

  private static BandFrequency toBandFrequency(GroupFrequencyRequest request) {
    return new BandFrequency(
        request.bandId(),
        request.frequency().strip(),
        Texts.stripToNull(request.backupFrequency()));
  }

  private static BusinessRuleException bandUnknown() {
    return new BusinessRuleException(
        "BAND_UNKNOWN", "One of the Bands can't be chosen any more. Choose another one.");
  }
}
