import { type Map as LeafletMap, TileLayer } from 'leaflet';
import { useCallback } from 'react';
import { useMapLayer } from '../hooks/useMapLayer';

const CREDIT =
  '© <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noopener noreferrer">OpenStreetMap contributors</a>';

/** The most detailed images that OpenStreetMap has. */
const MAX_ZOOM = 19;

interface OpenStreetMapLayerProps {
  map: LeafletMap;
  tileUrl: string;
}

/**
 * OpenStreetMap wants to know which website shows its images, and NCM otherwise tells other
 * servers nothing. So only these requests name NCM's domain, never the page.
 */
export function OpenStreetMapLayer({ map, tileUrl }: OpenStreetMapLayerProps) {
  const createTileLayer = useCallback(
    () =>
      new TileLayer(tileUrl, {
        attribution: CREDIT,
        maxZoom: MAX_ZOOM,
        referrerPolicy: 'strict-origin',
      }),
    [tileUrl],
  );
  useMapLayer(map, createTileLayer);

  return null;
}
