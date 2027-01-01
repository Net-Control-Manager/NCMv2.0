import { AdminPage } from '../../../components/AdminPage';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { useEmailLayout } from '../hooks/useEmailLayout';
import { LayoutEditor } from './LayoutEditor';

export function EmailLayoutPage() {
  const { data: layout, error } = useEmailLayout();

  return (
    <AdminPage title="Layout of all emails">
      {error && <ProblemMessage error={error} />}
      {layout && <LayoutEditor layout={layout} />}
    </AdminPage>
  );
}
