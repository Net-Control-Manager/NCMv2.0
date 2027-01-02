import type { StationLocationResponse } from '../../../api';
import { FactList } from '../../../components/FactList';

const COORDINATE_DECIMALS = 5;

/** Everything NCM knows about a location. Leaves out what is missing. */
export function LocationDetails({ location }: { location: StationLocationResponse }) {
  return <FactList facts={describe(location)} />;
}

function describe(location: StationLocationResponse) {
  const { latitude, longitude, isLocationTyped } = location;
  const isKnown = latitude !== undefined && longitude !== undefined;
  return [
    ['Coordinates', isKnown ? formatCoordinates(latitude, longitude) : undefined],
    ['Grid square', location.gridSquare],
    ['what3words', location.what3words],
    ['County', location.county],
    ['City', location.city],
    ['State', location.state],
    ['ZIP code', location.zip],
    ['Source', isKnown ? describeSource(isLocationTyped) : undefined],
  ] as const;
}

function formatCoordinates(latitude: number, longitude: number) {
  return `${latitude.toFixed(COORDINATE_DECIMALS)}, ${longitude.toFixed(COORDINATE_DECIMALS)}`;
}

function describeSource(isTyped: boolean) {
  return isTyped ? 'Typed by an Admin' : 'Address on the FCC license';
}
