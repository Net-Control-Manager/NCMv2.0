import { render, screen } from '@testing-library/react';
import { StrictMode } from 'react';
import { expect, test } from 'vitest';
import { LocationMap } from './LocationMap';

function mapAt(latitude: number, longitude: number) {
  return (
    <StrictMode>
      <LocationMap
        label="N0CALL"
        latitude={latitude}
        longitude={longitude}
        tileUrl="https://tiles.example/{z}/{x}/{y}.png"
      />
    </StrictMode>
  );
}

function tileAddresses(container: HTMLElement) {
  return [...container.querySelectorAll<HTMLImageElement>('.leaflet-tile')].map(({ src }) => src);
}

test('A27_AC17_theMapHasOneMarkerAndOneCredit', () => {
  const { container } = render(mapAt(38.9142, -94.3781));

  expect(screen.getAllByAltText('N0CALL')).toHaveLength(1);
  expect(screen.getAllByRole('link', { name: 'OpenStreetMap contributors' })).toHaveLength(1);
  expect(tileAddresses(container)).toEqual(['https://tiles.example/14/3896/6266.png']);
});

test('A27_AC17_theMapFollowsAChangedLocation', () => {
  const { container, rerender } = render(mapAt(38.9142, -94.3781));

  rerender(mapAt(18.4655, -66.1057));

  expect(screen.getAllByAltText('N0CALL')).toHaveLength(1);
  expect(screen.getAllByRole('link', { name: 'OpenStreetMap contributors' })).toHaveLength(1);
  expect(tileAddresses(container)).toEqual(['https://tiles.example/14/5183/7336.png']);
});

test('A27_AC17_theMapIsRemovedWithItsDialog', () => {
  const { container, unmount } = render(mapAt(38.9142, -94.3781));

  unmount();

  expect(container).toBeEmptyDOMElement();
});
