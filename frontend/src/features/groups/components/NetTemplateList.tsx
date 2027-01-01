import { useMemo } from 'react';
import { deleteNetTemplate, type NetTemplateResponse } from '../../../api';
import { ActionOutcome } from '../../../components/ActionOutcome';
import { Button } from '../../../components/Button';
import { ButtonLink } from '../../../components/ButtonLink';
import { CompleteListTable } from '../../../components/CompleteListTable';
import { ConfirmDialog } from '../../../components/ConfirmDialog';
import { Icon } from '../../../components/Icon';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { explainConflict } from '../../../lib/problem';
import { useAskedRemoval } from '../hooks/useAskedRemoval';
import { useNetTemplates } from '../hooks/useNetTemplates';
import { useRollCalls } from '../hooks/useRollCalls';
import { NET_TEMPLATE_COLUMNS, toListedNetTemplate } from '../netTemplateColumns';
import { ArrivalMessage } from './ArrivalMessage';

/** The table of a Group's Net Templates (spec A3.4 AC1, AC8). */
export function NetTemplateList({ groupId }: { groupId: string }) {
  const { data: netTemplates, error: loadingError } = useNetTemplates(groupId);
  const { data: rollCalls } = useRollCalls(groupId);
  const { asked, ask, isPending, outcome, question } = useAskedRemoval(
    async ({ id: netTemplateId, name, version }: NetTemplateResponse) => {
      await deleteNetTemplate({ path: { groupId, netTemplateId }, query: { version } });
      return `The Net Template “${name}” is deleted.`;
    },
  );
  const rows = useMemo(
    () => netTemplates?.map((entry) => toListedNetTemplate(groupId, entry, rollCalls ?? [])),
    [groupId, netTemplates, rollCalls],
  );

  return (
    <>
      {/* Not beside newer news. */}
      {!outcome.children && !outcome.error && <ArrivalMessage />}
      <ActionOutcome
        {...outcome}
        error={explainConflict(
          outcome.error,
          'Another manager changed this Net Template first, so it isn’t deleted. Look at it, and delete it again if you still want to.',
        )}
      />
      {!rows && (loadingError ? <ProblemMessage error={loadingError} /> : <p>Loading…</p>)}
      {rows && (
        <CompleteListTable
          label="Net Templates"
          columns={NET_TEMPLATE_COLUMNS}
          rows={rows}
          initialSort={{ id: 'name', desc: false }}
          emptyText="There are no Net Templates yet."
          rowActions={({ id, name, path }) => (
            <>
              <ButtonLink variant="secondary" to={path} aria-label={`Edit ${name}`}>
                <Icon name="pencil" />
              </ButtonLink>
              <Button
                variant="secondary"
                isBusy={isPending}
                aria-label={`Delete ${name}`}
                onClick={() => {
                  ask(netTemplates?.find((netTemplate) => netTemplate.id === id));
                }}
              >
                Delete
              </Button>
            </>
          )}
        />
      )}
      <ConfirmDialog
        title="Delete this Net Template?"
        description={`“${asked?.name ?? ''}” can't be used for new nets any more. You can't bring it back.`}
        confirmLabel="Delete Net Template"
        {...question}
      />
    </>
  );
}
