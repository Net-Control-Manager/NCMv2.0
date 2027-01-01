import { lazy, Suspense } from 'react';
import type { StationLocationResponse } from '../../../api';
import { LocationDetails } from './LocationDetails';

/** Loaded when it is first shown, because Leaflet is large and only the map needs it. */
const LocationMap = lazy(async () => ({ default: (await import('./LocationMap')).LocationMap }));

interface StationLocationProps {
  callsign: string;
  location: StationLocationResponse;
}

export function StationLocation({ callsign, location }: StationLocationProps) {
  const { latitude, longitude, mapTileUrl } = location;
  const isKnown = latitude !== undefined && longitude !== undefined;

  return (
    <>
      <LocationDetails location={location} />
      {isKnown ? (
        <Suspense fallback={<p>Loading the map…</p>}>
          <LocationMap
            label={callsign}
            latitude={latitude}
            longitude={longitude}
            tileUrl={mapTileUrl}
          />
        </Suspense>
      ) : (
        <p>This Station has no location, so there is no map.</p>
      )}
    </>
  );
}
