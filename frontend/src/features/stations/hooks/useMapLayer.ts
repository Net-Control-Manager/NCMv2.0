import type { Layer, Map as LeafletMap } from 'leaflet';
import { useEffect } from 'react';

/** Shows one layer on the map. Wrap `createLayer` in `useCallback`: a new function replaces it. */
export function useMapLayer(map: LeafletMap, createLayer: () => Layer) {
  useEffect(() => {
    const layer = createLayer().addTo(map);
    return () => {
      layer.remove();
    };
  }, [map, createLayer]);
}
