import { ComingLater } from '../../../components/ComingLater';
import { SectionBox } from '../../../components/SectionBox';

interface ComingLaterSectionProps {
  title: string;
  /** What will be here. */
  content: string;
  isHidden: boolean;
}

/** A section that isn't built yet. */
export function ComingLaterSection({ title, content, isHidden }: ComingLaterSectionProps) {
  return (
    <SectionBox title={title} isHidden={isHidden}>
      <ComingLater label={content} isCentered />
    </SectionBox>
  );
}
