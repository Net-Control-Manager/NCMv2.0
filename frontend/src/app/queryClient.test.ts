import { expect, test } from 'vitest';
import { ACCOUNT_QUERY_KEY } from '../hooks/useAccount';
import { ADMINS_QUERY_KEY } from '../hooks/useAdminAction';
import { GROUPS_QUERY_KEY } from '../hooks/useGroups';
import { SESSION_QUERY_KEY } from '../hooks/useSession';
import { createQueryClient } from './queryClient';

test.each([
  ['GUEST', undefined],
  ['ADMIN', undefined],
  ['USER', { email: 'first@example.com' }],
])('when the visitor is %s, the loaded User account is %o', async (visitor, expected) => {
  const queryClient = createQueryClient();
  queryClient.setQueryData(ACCOUNT_QUERY_KEY, { email: 'first@example.com' });

  await queryClient.query({
    queryKey: SESSION_QUERY_KEY,
    queryFn: () => ({ visitor }),
  });

  expect(queryClient.getQueryData(ACCOUNT_QUERY_KEY)).toEqual(expected);
});

test.each([
  ['GUEST', undefined],
  ['ADMIN', undefined],
  ['USER', [{ name: 'Example Group' }]],
])('A32_AC2_when the visitor is %s, the loaded Groups are %o', async (visitor, expected) => {
  const queryClient = createQueryClient();
  const listKey = [...GROUPS_QUERY_KEY, 'list'];
  queryClient.setQueryData(listKey, [{ name: 'Example Group' }]);

  await queryClient.query({
    queryKey: SESSION_QUERY_KEY,
    queryFn: () => ({ visitor }),
  });

  expect(queryClient.getQueryData(listKey)).toEqual(expected);
});

test.each([
  ['GUEST', undefined],
  ['USER', undefined],
  ['ADMIN', { email: 'first@example.com' }],
])('when the visitor is %s, the loaded Admin account is %o', async (visitor, expected) => {
  const queryClient = createQueryClient();
  const ownAdminKey = [...ADMINS_QUERY_KEY, 'own'];
  queryClient.setQueryData(ownAdminKey, { email: 'first@example.com' });

  await queryClient.query({
    queryKey: SESSION_QUERY_KEY,
    queryFn: () => ({ visitor }),
  });

  expect(queryClient.getQueryData(ownAdminKey)).toEqual(expected);
});
