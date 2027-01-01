import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';
import { LoadingPage } from '../../../components/LoadingPage';
import { NotFoundPage } from '../../../components/NotFoundPage';
import { Page } from '../../../components/Page';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { SectionLinks } from '../../../components/SectionLinks';
import { UnsavedWorkGuard } from '../../../components/UnsavedWorkGuard';
import { readProblem } from '../../../lib/problem';
import {
  GROUP_SECTIONS,
  type GroupSectionId,
  groupSectionPath,
  isPathOfGroup,
} from '../groupSections';
import { useGroup } from '../hooks/useGroup';
import { GroupSections } from './GroupSections';

interface LoadedGroupPageProps {
  groupId: string;
  section: GroupSectionId;
}

export function LoadedGroupPage({ groupId, section }: LoadedGroupPageProps) {
  const { data: group, error, refetch } = useGroup(groupId);

  // Also while the page is open: someone else may have deleted the Group or removed this User.
  if (readProblem(error)?.code === 'NOT_FOUND') return <NotFoundPage />;
  if (group) {
    return (
      <Page title={group.name} isWide>
        <SectionLinks
          label="Sections of the Group"
          sections={GROUP_SECTIONS}
          currentSection={section}
          addressOf={(id) => groupSectionPath(groupId, id)}
        />
        <UnsavedWorkGuard isSamePage={(path) => isPathOfGroup(groupId, path)}>
          <GroupSections group={group} current={section} />
        </UnsavedWorkGuard>
      </Page>
    );
  }
  if (!error) return <LoadingPage />;
  return (
    <Page title="NCM">
      <ProblemMessage error={error} />
      <ButtonRow>
        <Button onClick={() => void refetch()}>Try again</Button>
      </ButtonRow>
    </Page>
  );
}
