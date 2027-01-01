import {
  addGroupFrequency,
  addGroupFrequencyAsAdmin,
  changeGroupFrequency,
  changeGroupFrequencyAsAdmin,
  type ChangeGroupFrequencyRequest,
  getBands,
  getClosings,
  getClosingsAsAdmin,
  getDefaultEntries,
  getGroup,
  getGroupAsAdmin,
  getGroupManagers,
  getGroupManagersAsAdmin,
  getGroupTypes,
  getManagerInvitations,
  getManagerInvitationsAsAdmin,
  getNetTemplates,
  getNetTemplatesAsAdmin,
  getPreambles,
  getPreamblesAsAdmin,
  getRollCalls,
  getRollCallsAsAdmin,
  type GroupFrequencyRequest,
  type GroupManagerResponse,
  type GroupResponse,
  type GroupTextResponse,
  inviteGroupManager,
  inviteGroupManagerAsAdmin,
  type InviteManagerRequest,
  type ListedManagerResponse,
  type ManagerInvitationResponse,
  type NetTemplateResponse,
  removeGroupFrequency,
  removeGroupFrequencyAsAdmin,
  removeGroupManager,
  removeGroupManagerAsAdmin,
  reorderGroupFrequencies,
  reorderGroupFrequenciesAsAdmin,
  type ReorderGroupFrequenciesRequest,
  type RollCallResponse,
  withdrawManagerInvitation,
  withdrawManagerInvitationAsAdmin,
} from '../api';

type Answer<Data> = Promise<{ data: Data }>;
type Load<Data> = (request: { path: { groupId: string }; signal?: AbortSignal }) => Answer<Data>;
type LoadChoices = (request: { signal?: AbortSignal }) => Answer<{ id: string; name: string }[]>;
type Change<Ids extends string, Rest = unknown> = (
  request: { path: Record<'groupId' | Ids, string> } & Rest,
) => Promise<unknown>;

/** What managers see of each other, and what an Admin sees of them. */
export type ShownManager = Omit<GroupManagerResponse, 'isYou'> &
  Partial<Pick<GroupManagerResponse, 'isYou'> & Pick<ListedManagerResponse, 'isSuspended'>>;

/** What both the managers of a Group and Admins do with it, with an endpoint for each of them. */
export interface GroupEndpoints {
  getGroup: Load<GroupResponse>;
  getManagers: Load<ShownManager[]>;
  getInvitations: Load<ManagerInvitationResponse[]>;
  getNetTemplates: Load<NetTemplateResponse[]>;
  getRollCalls: Load<RollCallResponse[]>;
  getPreambles: Load<GroupTextResponse[]>;
  getClosings: Load<GroupTextResponse[]>;
  /** Those that this visitor can choose, besides what the Group already uses. */
  getGroupTypes: LoadChoices;
  getBands: LoadChoices;
  addFrequency: Change<never, { body: GroupFrequencyRequest }>;
  changeFrequency: Change<'frequencyId', { body: ChangeGroupFrequencyRequest }>;
  removeFrequency: Change<'frequencyId', { query: { version: number } }>;
  reorderFrequencies: Change<never, { body: ReorderGroupFrequenciesRequest }>;
  inviteManager: Change<never, { body: InviteManagerRequest }>;
  withdrawInvitation: Change<'invitationId'>;
  removeManager: Change<'managerId'>;
}

export const MANAGER_ENDPOINTS: GroupEndpoints = {
  getGroup,
  getManagers: getGroupManagers,
  getInvitations: getManagerInvitations,
  getNetTemplates,
  getRollCalls,
  getPreambles,
  getClosings,
  getGroupTypes,
  getBands,
  addFrequency: addGroupFrequency,
  changeFrequency: changeGroupFrequency,
  removeFrequency: removeGroupFrequency,
  reorderFrequencies: reorderGroupFrequencies,
  inviteManager: inviteGroupManager,
  withdrawInvitation: withdrawManagerInvitation,
  removeManager: removeGroupManager,
};

/** Everything else is missing for Admins on purpose (spec A3.7 AC3). */
export const ADMIN_ENDPOINTS: GroupEndpoints = {
  getGroup: getGroupAsAdmin,
  getManagers: getGroupManagersAsAdmin,
  getInvitations: getManagerInvitationsAsAdmin,
  getNetTemplates: getNetTemplatesAsAdmin,
  getRollCalls: getRollCallsAsAdmin,
  getPreambles: getPreamblesAsAdmin,
  getClosings: getClosingsAsAdmin,
  getGroupTypes: ({ signal }) => getDefaultEntries({ query: { kind: 'GROUP_TYPE' }, signal }),
  getBands: ({ signal }) => getDefaultEntries({ query: { kind: 'BAND' }, signal }),
  addFrequency: addGroupFrequencyAsAdmin,
  changeFrequency: changeGroupFrequencyAsAdmin,
  removeFrequency: removeGroupFrequencyAsAdmin,
  reorderFrequencies: reorderGroupFrequenciesAsAdmin,
  inviteManager: inviteGroupManagerAsAdmin,
  withdrawInvitation: withdrawManagerInvitationAsAdmin,
  removeManager: removeGroupManagerAsAdmin,
};
