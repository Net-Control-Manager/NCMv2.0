import { FormProvider, useForm } from 'react-hook-form';
import { Button } from '../../../components/Button';
import { SectionBox } from '../../../components/SectionBox';
import { TextField } from '../../../components/TextField';
import { SampleControls } from './SampleControls';
import styles from './StationCheckIn.module.css';

export function StationCheckIn() {
  const form = useForm();

  return (
    <SectionBox title="Station Check-In">
      <SampleControls label="Check in a Station">
        <FormProvider {...form}>
          <div className={styles.fields}>
            <TextField name="callsign" label="Callsign" isLabelHidden placeholder="Callsign" />
            <TextField name="name" label="Name" isLabelHidden placeholder="Name" />
            <TextField name="traffic" label="Traffic" isLabelHidden placeholder="Tfc" />
            <Button>Check In</Button>
          </div>
        </FormProvider>
      </SampleControls>
    </SectionBox>
  );
}
