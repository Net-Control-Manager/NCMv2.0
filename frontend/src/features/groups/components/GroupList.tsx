import { ProblemMessage } from '../../../components/ProblemMessage';
import { useGroups } from '../../../hooks/useGroups';
import { GroupCard } from './GroupCard';
import styles from './GroupList.module.css';

export function GroupList() {
  const { data: groups, error } = useGroups();

  if (!groups) {
    return error ? <ProblemMessage error={error} /> : <p role="status">Loading…</p>;
  }
  if (groups.length === 0) {
    return (
      <p>
        You don&apos;t manage a Group yet. Create one, or ask a manager of your Group to invite you.
      </p>
    );
  }
  return (
    <ul className={styles.cards} aria-label="Groups that you manage">
      {groups.map((group) => (
        <GroupCard key={group.id} group={group} />
      ))}
    </ul>
  );
}
