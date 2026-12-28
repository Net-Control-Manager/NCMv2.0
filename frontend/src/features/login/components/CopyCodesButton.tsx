import { useState } from 'react';
import { Button } from '../../../components/Button';

const LABELS = {
  ready: 'Copy codes',
  copied: 'Copied',
  failed: 'Copying failed. Select the codes instead.',
};

export function CopyCodesButton({ codes }: { codes: string[] }) {
  const [result, setResult] = useState<keyof typeof LABELS>('ready');

  function copyCodes() {
    navigator.clipboard.writeText(codes.join('\n')).then(
      () => {
        setResult('copied');
      },
      () => {
        setResult('failed');
      },
    );
  }

  return (
    <Button variant="secondary" autoFocus onClick={copyCodes}>
      <span aria-live="polite">{LABELS[result]}</span>
    </Button>
  );
}
