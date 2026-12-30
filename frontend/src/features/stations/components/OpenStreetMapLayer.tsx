import { TileLayer } from 'react-leaflet';

const CREDIT =
  '© <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noopener noreferrer">OpenStreetMap contributors</a>';

/** The most detailed images that OpenStreetMap has. */
const MAX_ZOOM = 19;

/**
 * OpenStreetMap wants to know which website shows its images, and NCM otherwise tells other
 * servers nothing. So only these requests name NCM's domain, never the page.
 */
export function OpenStreetMapLayer({ tileUrl }: { tileUrl: string }) {
  return (
    <TileLayer
      url={tileUrl}
      attribution={CREDIT}
      maxZoom={MAX_ZOOM}
      referrerPolicy="strict-origin"
    />
  );
}
