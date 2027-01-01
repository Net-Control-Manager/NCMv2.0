import { Icon, type Map as LeafletMap, Marker } from 'leaflet';
// Files of their own: Vite would put such small images into the code, which our
// Content-Security-Policy blocks.
import iconUrl from 'leaflet/dist/images/marker-icon.png?no-inline';
import iconRetinaUrl from 'leaflet/dist/images/marker-icon-2x.png?no-inline';
import shadowUrl from 'leaflet/dist/images/marker-shadow.png?no-inline';
import { useCallback } from 'react';
import { useMapLayer } from '../hooks/useMapLayer';

/** Leaflet's own marker, whose point is at the bottom. */
const ICON = new Icon({
  iconUrl,
  iconRetinaUrl,
  shadowUrl,
  iconSize: [25, 41],
  iconAnchor: [12, 41],
  shadowSize: [41, 41],
});

interface LocationMarkerProps {
  map: LeafletMap;
  /** What is there, for screen readers. */
  label: string;
  latitude: number;
  longitude: number;
}

export function LocationMarker({ map, label, latitude, longitude }: LocationMarkerProps) {
  const createMarker = useCallback(
    () => new Marker([latitude, longitude], { icon: ICON, alt: label, interactive: false }),
    [label, latitude, longitude],
  );
  useMapLayer(map, createMarker);

  return null;
}
