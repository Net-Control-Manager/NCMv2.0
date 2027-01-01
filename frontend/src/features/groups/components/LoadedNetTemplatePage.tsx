import { useCallback, useState } from 'react';
import { ButtonLink } from '../../../components/ButtonLink';
import { LoadingPage } from '../../../components/LoadingPage';
import { NotFoundPage } from '../../../components/NotFoundPage';
import { Page } from '../../../components/Page';
import { SectionBox } from '../../../components/SectionBox';
import { UnsavedWorkGuard } from '../../../components/UnsavedWorkGuard';
import { readProblem } from '../../../lib/problem';
import { groupSectionPath, NEW_NET_TEMPLATE, netTemplatePath } from '../groupSections';
import { useGroup } from '../hooks/useGroup';
import { useNetTemplates } from '../hooks/useNetTemplates';
import { useRollCalls } from '../hooks/useRollCalls';
import { NetTemplateEditor } from './NetTemplateEditor';
import { NotLoadedPage } from './NotLoadedPage';

interface LoadedNetTemplatePageProps {
  groupId: string;
  /** Undefined for a new one. */
  netTemplateId: string | undefined;
}

export function LoadedNetTemplatePage({ groupId, netTemplateId }: LoadedNetTemplatePageProps) {
  const group = useGroup(groupId);
  const netTemplates = useNetTemplates(groupId);
  const rollCalls = useRollCalls(groupId);
  const listed = netTemplates.data?.find(({ id }) => id === netTemplateId);
  // Stays if another manager deletes it while the page is open, so nothing typed is lost.
  const [lastKnown, setLastKnown] = useState(listed);
  if (listed && listed !== lastKnown) setLastKnown(listed);
  const netTemplate = listed ?? lastKnown;

  const path = netTemplatePath(groupId, netTemplateId ?? NEW_NET_TEMPLATE);
  const isSamePage = useCallback((nextPath: string) => nextPath === path, [path]);

  if (readProblem(group.error)?.code === 'NOT_FOUND') return <NotFoundPage />;
  if (!group.data || !netTemplates.data || !rollCalls.data) {
    const missing = [group, netTemplates, rollCalls].filter(({ data }) => !data);
    return (
      <NotLoadedPage
        error={missing.find(({ error }) => error)?.error}
        onTryAgain={() => {
          missing.forEach(({ refetch }) => void refetch());
        }}
      />
    );
  }
  if (netTemplateId && !netTemplate) {
    // The list may be from before someone else created it.
    return netTemplates.isFetching ? <LoadingPage /> : <NotFoundPage />;
  }
  return (
    <Page
      title={netTemplateId ? 'Edit Net Template' : 'Create a Net Template'}
      isWide
      actions={
        <ButtonLink variant="secondary" to={groupSectionPath(groupId, 'templates')}>
          Back to Net Templates
        </ButtonLink>
      }
    >
      <UnsavedWorkGuard isSamePage={isSamePage}>
        <SectionBox title={group.data.name}>
          <NetTemplateEditor
            group={group.data}
            netTemplate={netTemplate}
            isGone={!!netTemplate && !listed}
          />
        </SectionBox>
      </UnsavedWorkGuard>
    </Page>
  );
}
