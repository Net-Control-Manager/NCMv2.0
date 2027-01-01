import { useState } from 'react';
import { useAddGroupManager } from '../hooks/useAddGroupManager';
import type { ManagerOutcome } from '../hooks/useNewGroup';
import { useSchemaForm } from '../hooks/useSchemaForm';
import { managerSchema } from '../lib/groupRules';
import { ErrorMessage } from './ErrorMessage';
import { Form } from './Form';
import { ManagerField } from './ManagerField';
import styles from './ManagerOutcomeItem.module.css';

interface ManagerOutcomeItemProps {
  groupId: string;
  outcome: ManagerOutcome;
}

/** Says that a manager was added or invited. If that failed, it can be corrected and tried again. */
export function ManagerOutcomeItem({ groupId, outcome }: ManagerOutcomeItemProps) {
  const form = useSchemaForm(managerSchema, { contact: outcome.contact });
  const { mutateAsync: addManager, data: success = outcome.success } = useAddGroupManager();
  const [firstProblem, setFirstProblem] = useState(outcome.error);

  return (
    <li className={styles.item}>
      <p role="status" className={styles.success}>
        {success}
      </p>
      {!success && (
        <Form
          form={form}
          onSubmit={({ contact }) => {
            setFirstProblem(undefined);
            return addManager({ groupId, contact });
          }}
          submitLabel="Try again"
          isWide
        >
          {firstProblem && (
            <ErrorMessage>
              {outcome.contact} was not added. {firstProblem}
            </ErrorMessage>
          )}
          <ManagerField name="contact" />
        </Form>
      )}
    </li>
  );
}
