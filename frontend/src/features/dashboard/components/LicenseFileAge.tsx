import { DateTime } from '../../../components/DateTime';

const DAY_IN_MS = 24 * 60 * 60 * 1000;

interface LicenseFileAgeProps {
  label: string;
  /** Missing before the first import. */
  fileDate: string | undefined;
}

export function LicenseFileAge({ label, fileDate }: LicenseFileAgeProps) {
  if (!fileDate) return <p>{label}: not imported yet</p>;
  return (
    <p>
      {label}: <DateTime value={fileDate} /> ({describeAge(fileDate)})
    </p>
  );
}

function describeAge(fileDate: string) {
  const days = Math.floor((Date.now() - new Date(fileDate).getTime()) / DAY_IN_MS);
  if (days < 1) return 'less than a day old';
  return days === 1 ? '1 day old' : `${String(days)} days old`;
}
