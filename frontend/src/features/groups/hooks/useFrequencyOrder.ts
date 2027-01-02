import { useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import type { GroupFrequencyResponse, GroupResponse, SeenGroupFrequency } from '../../../api';
import { useGroupAccess } from '../../../hooks/useGroupAccess';
import { useGroupChange } from '../../../hooks/useGroupChange';
import { explainConflict, isConflict } from '../../../lib/problem';
import { groupQuery } from './useGroup';

const toSeen = ({ id, version }: GroupFrequencyResponse): SeenGroupFrequency => ({ id, version });

/** The chosen order for what is still there, and then what is new. */
function applyOrder(chosen: SeenGroupFrequency[], latest: GroupFrequencyResponse[]) {
  const placeOf = ({ id }: GroupFrequencyResponse) => {
    const place = chosen.findIndex((seen) => seen.id === id);
    return place === -1 ? chosen.length : place;
  };
  return latest.toSorted((one, other) => placeOf(one) - placeOf(other)).map(toSeen);
}

/**
 * A new order of a Group's frequencies. It is sent once, when it is final, with the versions that
 * this manager saw. After a conflict, the chosen order stays and can be saved again.
 */
export function useFrequencyOrder(
  { id: groupId, frequencies }: GroupResponse,
  onSaved: () => void,
) {
  const queryClient = useQueryClient();
  const access = useGroupAccess();
  const [order, setOrder] = useState(() => frequencies.map(toSeen));
  const { mutate, isPending, error } = useGroupChange((newOrder: SeenGroupFrequency[]) =>
    access.endpoints.reorderFrequencies({ path: { groupId }, body: { frequencies: newOrder } }),
  );

  function move(movedId: string, step: 1 | -1) {
    const place = order.findIndex(({ id }) => id === movedId);
    const moved = order.slice(place, place + 1);
    setOrder(order.toSpliced(place, 1).toSpliced(place + step, 0, ...moved));
  }

  function save() {
    mutate(order, {
      onSuccess: onSaved,
      onError: (refusal) => {
        const latest = queryClient.getQueryData(groupQuery(access, groupId).queryKey);
        if (latest && isConflict(refusal)) setOrder(applyOrder(order, latest.frequencies));
      },
    });
  }

  return {
    /** In the chosen order. */
    rows: order.flatMap(({ id }) => frequencies.find((frequency) => frequency.id === id) ?? []),
    isChanged: order.some(({ id }, index) => frequencies[index]?.id !== id),
    move,
    save,
    isPending,
    error: explainConflict(
      error,
      'Someone else changed the frequencies first. Your order is kept. Check it, and save it again.',
    ),
  };
}
