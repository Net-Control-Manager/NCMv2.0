import { createContext, useContext } from 'react';
import { type GroupEndpoints, MANAGER_ENDPOINTS } from '../lib/groupEndpoints';
import { GROUPS_QUERY_KEY } from './useGroups';

/** How a page gets at Groups: as the User who manages them, or as an Admin. */
export interface GroupAccess {
  /** An Admin sees everything of any Group, but changes only a part of it (spec A3.7 AC2, AC3). */
  isAdmin: boolean;
  /** Starts the address of every page of a Group. The API has the same one for its logo. */
  groupsPath: '/groups' | '/admin/groups';
  /** Starts the key of every query, so that what an Admin loaded never mixes with a User's Groups. */
  queryKey: readonly string[];
  endpoints: GroupEndpoints;
  /** Runs a change. For an Admin, it asks for a new code first if NCM wants one. */
  run: <Result>(change: () => Promise<Result>) => Promise<Result>;
}

const MANAGER_ACCESS: GroupAccess = {
  isAdmin: false,
  groupsPath: '/groups',
  queryKey: GROUPS_QUERY_KEY,
  endpoints: MANAGER_ENDPOINTS,
  run: (change) => change(),
};

/** `AdminGroupAccess` provides it in the portal. Everywhere else it is the one of a manager. */
export const GroupAccessContext = createContext(MANAGER_ACCESS);

export function useGroupAccess() {
  return useContext(GroupAccessContext);
}

/** The start of every key for one Group: its details and its managers. */
export const groupQueryKey = ({ queryKey }: GroupAccess, groupId: string) => [
  ...queryKey,
  'group',
  groupId,
];
