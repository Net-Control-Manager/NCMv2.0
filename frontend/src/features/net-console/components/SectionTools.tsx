import { Button } from '../../../components/Button';
import { HiddenText } from '../../../components/HiddenText';
import { Icon } from '../../../components/Icon';
import { SAMPLE_NOTICE_ID } from '../sampleNet';

/** What can be changed about a table, in the band of its title. It does nothing until M.A4. */
export function SectionTools() {
  return (
    <>
      <Button variant="secondary" disabled aria-describedby={SAMPLE_NOTICE_ID}>
        <Icon name="filter" />
        <HiddenText>Filter</HiddenText>
      </Button>
      <Button variant="secondary" disabled aria-describedby={SAMPLE_NOTICE_ID}>
        <Icon name="columns" />
        <HiddenText>Choose columns</HiddenText>
      </Button>
    </>
  );
}
