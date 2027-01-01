import { Control, Map as LeafletMap } from 'leaflet';
import { useCallback, useEffect, useState } from 'react';

const STREET_LEVEL_ZOOM = 14;

/** A map that shows the given place. Attach the ref to the element that holds it. */
export function useLeafletMap(latitude: number, longitude: number) {
  const [map, setMap] = useState<LeafletMap>();

  const containerRef = useCallback((container: HTMLDivElement) => {
    const newMap = new LeafletMap(container, { attributionControl: false });
    newMap.addControl(new Control.Attribution({ prefix: false }));
    setMap(newMap);
    return () => {
      newMap.remove();
    };
  }, []);

  useEffect(() => {
    map?.setView([latitude, longitude], STREET_LEVEL_ZOOM);
  }, [map, latitude, longitude]);

  return { containerRef, map };
}
