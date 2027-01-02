import { FactList } from '../../../components/FactList';
import { frequencyText } from '../frequencyTexts';
import type { ListedNetTemplate } from '../netTemplateColumns';
import { ShownText } from './ShownText';

/** Everything in a Net Template. */
export function ShownNetTemplate({ netTemplate }: { netTemplate: ListedNetTemplate }) {
  const { defaultNetName, netType, bands, frequencies, rollCall } = netTemplate;
  const frequencyLines = frequencies
    .map(({ band, ...frequency }) => frequencyText({ ...frequency, bandName: band.name }))
    .join('\n');

  return (
    <FactList
      facts={[
        ['Default net name', defaultNetName],
        ['Net Type', netType],
        ['Net Bands', bands ?? 'None'],
        ['Frequencies', frequencyLines ? <ShownText>{frequencyLines}</ShownText> : 'None'],
        ['Roll Call', rollCall ?? 'None'],
      ]}
    />
  );
}
