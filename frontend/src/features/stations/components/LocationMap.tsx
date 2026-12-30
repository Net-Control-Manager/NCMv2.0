import 'leaflet/dist/leaflet.css';
import { AttributionControl, MapContainer } from 'react-leaflet';
import styles from './LocationMap.module.css';
import { LocationMarker } from './LocationMarker';
import { OpenStreetMapLayer } from './OpenStreetMapLayer';

const STREET_LEVEL_ZOOM = 14;

interface LocationMapProps {
  /** What is there, for screen readers. */
  label: string;
  position: [latitude: number, longitude: number];
  tileUrl: string;
}

export function LocationMap({ label, position, tileUrl }: LocationMapProps) {
  return (
    <MapContainer
      center={position}
      zoom={STREET_LEVEL_ZOOM}
      attributionControl={false}
      className={styles.map}
    >
      <AttributionControl prefix={false} />
      <OpenStreetMapLayer tileUrl={tileUrl} />
      <LocationMarker label={label} position={position} />
    </MapContainer>
  );
}
