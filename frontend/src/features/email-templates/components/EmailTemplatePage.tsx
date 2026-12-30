import { useParams } from 'react-router';
import { AdminPage } from '../../../components/AdminPage';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { useEmailTemplate } from '../hooks/useEmailTemplate';
import { TemplateEditor } from './TemplateEditor';

export function EmailTemplatePage() {
  const { templateKey = '' } = useParams();
  const { data: template, error } = useEmailTemplate(templateKey);

  return (
    <AdminPage title={`Email template: ${templateKey}`}>
      {error && <ProblemMessage error={error} />}
      {template && <TemplateEditor key={templateKey} template={template} />}
    </AdminPage>
  );
}
