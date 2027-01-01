import { FormProvider, useForm } from 'react-hook-form';
import { SectionBox } from '../../../components/SectionBox';
import { TextField } from '../../../components/TextField';
import { SampleControls } from './SampleControls';

export function CommandTerminal() {
  const form = useForm();

  return (
    <SectionBox title="Command Terminal">
      <SampleControls label="Enter a command">
        <FormProvider {...form}>
          <TextField
            name="command"
            label="Command"
            isLabelHidden
            placeholder="Enter Command Here..."
          />
        </FormProvider>
      </SampleControls>
    </SectionBox>
  );
}
