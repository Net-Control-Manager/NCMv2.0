import { useId, useState } from 'react';
import { HiddenText } from '../../../components/HiddenText';
import { CallsignForm } from './CallsignForm';
import styles from './NonHamOption.module.css';
import { SignInOption } from './SignInOption';

export function NonHamOption({ onSignedIn }: { onSignedIn: () => void }) {
  const [isExplained, setIsExplained] = useState(false);
  const explanationId = useId();

  return (
    <SignInOption
      title="Use NCM as a Non-Ham Station"
      description="eg: Emergency Coordinator, Event Manager, Government Liaison"
    >
      <div className={styles.controls}>
        <button
          type="button"
          className={styles.info}
          aria-label="About non-ham callsigns"
          aria-expanded={isExplained}
          aria-controls={explanationId}
          onClick={() => {
            setIsExplained(!isExplained);
          }}
        >
          <span className={styles.sign} aria-hidden="true">
            i
          </span>
        </button>
        <CallsignForm
          kind="NON_HAM"
          label="Non-ham callsign"
          submitLabel={<HiddenText>Use this callsign</HiddenText>}
          onSignedIn={onSignedIn}
        />
      </div>
      <p id={explanationId} className={styles.explanation} hidden={!isExplained}>
        Choose any free callsign of 3 to 20 letters, digits and hyphens that has at least one letter
        or digit and doesn&apos;t look like an FCC callsign. It is yours for 7 days, or until you
        sign out.
      </p>
    </SignInOption>
  );
}
