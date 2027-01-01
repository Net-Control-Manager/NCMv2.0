import { useState } from 'react';
import { type NewGroup, toContacts, toCreateGroupRequest } from '../lib/groupRules';
import { problemText } from '../lib/problem';
import { useAddGroupManager } from './useAddGroupManager';
import { useChangeGroupLogo } from './useChangeGroupLogo';
import { type CreatedGroup, useCreateGroup } from './useCreateGroup';

/** What became of one callsign or email address: a text about the success, or an error. */
export interface ManagerOutcome {
  contact: string;
  success?: string;
  error?: string;
}

export interface FailedLogo {
  logo: File;
  problem: string;
}

/** A Group that exists, and what became of the rest of the form. */
export interface NewGroupResult {
  group: CreatedGroup;
  /** An earlier try had created it, and what was changed in the form since then isn't saved. */
  hasUnsavedChanges: boolean;
  /** The logo that wasn't saved, and why. */
  failedLogo?: FailedLogo;
  managers: ManagerOutcome[];
}

/**
 * Creates a Group, and then adds its logo and managers. If one of these fails, the Group stays
 * (spec A3.2 AC8, AC12), and the result says what failed.
 */
export function useNewGroup(onCreated: (group: CreatedGroup) => void) {
  const { mutateAsync: createGroup } = useCreateGroup();
  const { mutateAsync: changeLogo } = useChangeGroupLogo();
  const { mutateAsync: addManager } = useAddGroupManager();
  const [result, setResult] = useState<NewGroupResult>();

  async function uploadLogo(groupId: string, logo: File): Promise<FailedLogo | undefined> {
    try {
      await changeLogo({ groupId, logo });
    } catch (error) {
      return { logo, problem: problemText(error) };
    }
  }

  async function addContact(groupId: string, contact: string): Promise<ManagerOutcome> {
    try {
      return { contact, success: await addManager({ groupId, contact }) };
    } catch (error) {
      return { contact, error: problemText(error) };
    }
  }

  /** Fails only if the Group wasn't created. */
  async function create(newGroup: NewGroup) {
    const { group, hasUnsavedChanges } = await createGroup(toCreateGroupRequest(newGroup));
    onCreated(group);
    const failedLogo = newGroup.logo && (await uploadLogo(group.id, newGroup.logo));
    const managers: ManagerOutcome[] = [];
    for (const contact of toContacts(newGroup)) {
      managers.push(await addContact(group.id, contact));
    }
    const created = { group, hasUnsavedChanges, failedLogo, managers };
    setResult(created);
    return created;
  }

  return { create, result };
}
