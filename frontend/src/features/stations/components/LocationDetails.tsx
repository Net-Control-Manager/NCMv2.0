import type { StationLocationResponse } from '../../../api';
import styles from './LocationDetails.module.css';

const COORDINATE_DECIMALS = 5;

/** Everything NCM knows about a location. Leaves out what is missing. */
export function LocationDetails({ location }: { location: StationLocationResponse }) {
  return (
    <dl className={styles.details}>
      {describe(location).map(([label, value]) => (
        <div key={label}>
          <dt className={styles.label}>{label}</dt>
          <dd className={styles.value}>{value}</dd>
        </div>
      ))}
    </dl>
  );
}

function describe(location: StationLocationResponse) {
  const { latitude, longitude, isLocationTyped } = location;
  const isKnown = latitude !== undefined && longitude !== undefined;
  const details: [string, string | undefined][] = [
    ['Coordinates', isKnown ? formatCoordinates(latitude, longitude) : undefined],
    ['Grid square', location.gridSquare],
    ['what3words', location.what3words],
    ['County', location.county],
    ['City', location.city],
    ['State', location.state],
    ['ZIP code', location.zip],
    ['Source', isKnown ? describeSource(isLocationTyped) : undefined],
  ];
  return details.filter(([, value]) => value);
}

function formatCoordinates(latitude: number, longitude: number) {
  return `${latitude.toFixed(COORDINATE_DECIMALS)}, ${longitude.toFixed(COORDINATE_DECIMALS)}`;
}

function describeSource(isTyped: boolean) {
  return isTyped ? 'Typed by an Admin' : 'Address on the FCC license';
}
