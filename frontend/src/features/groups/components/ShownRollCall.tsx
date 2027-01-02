import type { RollCallResponse } from '../../../api';

/** The callsigns of a Roll Call in their order. */
export function ShownRollCall({ rollCall: { callsigns } }: { rollCall: RollCallResponse }) {
  if (callsigns.length === 0) return <p>This Roll Call has no callsigns.</p>;
  return (
    <ol aria-label="Callsigns">
      {callsigns.map((callsign) => (
        <li key={callsign}>{callsign}</li>
      ))}
    </ol>
  );
}
