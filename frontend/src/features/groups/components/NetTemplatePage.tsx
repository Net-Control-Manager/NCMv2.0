import { useParams } from 'react-router';
import { z } from 'zod';
import { NotFoundPage } from '../../../components/NotFoundPage';
import { NEW_NET_TEMPLATE } from '../groupSections';
import { LoadedNetTemplatePage } from './LoadedNetTemplatePage';

const isId = (text: string) => z.guid().safeParse(text).success;

/** The editor for one Net Template of a Group, or for a new one (spec A3.4 AC2). */
export function NetTemplatePage() {
  const { groupId = '', netTemplateId = '' } = useParams();
  const isNew = netTemplateId === NEW_NET_TEMPLATE;

  if (!isId(groupId) || !(isNew || isId(netTemplateId))) return <NotFoundPage />;
  return (
    <LoadedNetTemplatePage
      key={`${groupId}/${netTemplateId}`}
      groupId={groupId}
      netTemplateId={isNew ? undefined : netTemplateId}
    />
  );
}
