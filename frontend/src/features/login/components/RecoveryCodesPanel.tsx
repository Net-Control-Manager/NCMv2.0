import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';
import { Dialog } from '../../../components/Dialog';
import { Panel } from '../../../components/Panel';
import { useStayOnPage } from '../hooks/useStayOnPage';
import { CopyCodesButton } from './CopyCodesButton';
import styles from './RecoveryCodesPanel.module.css';

interface RecoveryCodesPanelProps {
  codes: string[];
  onSaved: () => void;
}

/** The only time these codes are ever shown, so it can't be left by accident. */
export function RecoveryCodesPanel({ codes, onSaved }: RecoveryCodesPanelProps) {
  const blocker = useStayOnPage();

  return (
    <Panel
      title="Save your recovery codes"
      description="If you lose your authenticator app, these codes are the only way to log in. Each works once. Save them somewhere safe, such as a password manager: you can't see them again."
    >
      <ul className={styles.codes}>
        {codes.map((code) => (
          <li key={code}>{code}</li>
        ))}
      </ul>
      <ButtonRow>
        <CopyCodesButton codes={codes} />
        <Button onClick={onSaved}>I saved these codes</Button>
      </ButtonRow>
      <Dialog
        title="Save your codes first"
        description="You can't see these codes again after you leave this page."
        isOpen={blocker.state === 'blocked'}
        onClose={() => blocker.reset?.()}
      >
        <ButtonRow>
          <Button onClick={() => blocker.reset?.()}>Back to the codes</Button>
        </ButtonRow>
      </Dialog>
    </Panel>
  );
}
