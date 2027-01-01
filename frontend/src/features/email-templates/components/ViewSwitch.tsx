import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';

export type EditorView = 'text' | 'email';

interface ViewSwitchProps {
  view: EditorView;
  onChange: (view: EditorView) => void;
}

const VIEWS: Record<EditorView, string> = { text: 'Text', email: 'Preview' };

export function ViewSwitch({ view, onChange }: ViewSwitchProps) {
  return (
    <ButtonRow>
      {(['text', 'email'] as const).map((option) => (
        <Button
          key={option}
          variant={option === view ? 'primary' : 'secondary'}
          aria-pressed={option === view}
          onClick={() => {
            onChange(option);
          }}
        >
          {VIEWS[option]}
        </Button>
      ))}
    </ButtonRow>
  );
}
