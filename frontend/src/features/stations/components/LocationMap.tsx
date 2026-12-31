import 'leaflet/dist/leaflet.css';
import { useLeafletMap } from '../hooks/useLeafletMap';
import styles from './LocationMap.module.css';
import { LocationMarker } from './LocationMarker';
import { OpenStreetMapLayer } from './OpenStreetMapLayer';

interface LocationMapProps {
  /** What is there, for screen readers. */
  label: string;
  latitude: number;
  longitude: number;
  tileUrl: string;
}

export function LocationMap({ label, latitude, longitude, tileUrl }: LocationMapProps) {
  const { containerRef, map } = useLeafletMap(latitude, longitude);

  return (
    <div ref={containerRef} className={styles.map}>
      {map && (
        <>
          <OpenStreetMapLayer map={map} tileUrl={tileUrl} />
          <LocationMarker map={map} label={label} latitude={latitude} longitude={longitude} />
        </>
      )}
    </div>
  );
}
