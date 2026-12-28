import { expect, test } from 'vitest';
import { ACCOUNT_QUERY_KEY } from '../hooks/useAccount';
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
