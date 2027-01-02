/** The sections of a Group's page. The ID is also the end of the address; the first has none. */
export const GROUP_SECTIONS = [
  { id: 'information', label: 'Group Information', icon: 'idCard' },
  { id: 'managers', label: 'Group Managers', icon: 'operators' },
  { id: 'templates', label: 'Net Templates', icon: 'list' },
  { id: 'preambles', label: 'Preambles & Closings', icon: 'announce' },
  { id: 'pois', label: 'POIs', icon: 'map' },
] as const;

const FIRST_SECTION = GROUP_SECTIONS[0];

export type GroupSectionId = (typeof GROUP_SECTIONS)[number]['id'];

/** @param groupsPath of the `GroupAccess`, for the pages that Admins have too */
export function groupSectionPath(
  groupId: string,
  section: GroupSectionId = FIRST_SECTION.id,
  groupsPath = '/groups',
) {
  const page = `${groupsPath}/${groupId}`;
  return section === FIRST_SECTION.id ? page : `${page}/${section}`;
}

/** In place of the ID in the address of the editor, for a Net Template that doesn't exist yet. */
export const NEW_NET_TEMPLATE = 'new';

/** The editor of one Net Template. */
export function netTemplatePath(groupId: string, netTemplateId: string) {
  return `${groupSectionPath(groupId, 'templates')}/${netTemplateId}`;
}

/** Whether a path is one of the sections of this Group. */
export function isPathOfGroup(groupId: string, path: string, groupsPath: string) {
  return GROUP_SECTIONS.some(({ id }) => groupSectionPath(groupId, id, groupsPath) === path);
}

/** The section that an address names, or undefined if there is none with this name. */
export function findGroupSection(name: string | undefined): GroupSectionId | undefined {
  if (!name) return FIRST_SECTION.id;
  return GROUP_SECTIONS.find(({ id }) => id === name && id !== FIRST_SECTION.id)?.id;
}
