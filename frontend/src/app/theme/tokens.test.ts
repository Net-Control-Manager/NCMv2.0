import { expect, test } from 'vitest';
import tokensCss from './tokens.css?raw';

const TEXT = 4.5;
const SHAPE = 3;

/** Foreground, background, and the lowest contrast that WCAG AA allows between them. */
const PAIRS: [string, string, number][] = [
  ['text', 'background', TEXT],
  ['text', 'surface', TEXT],
  ['text', 'button-quiet-hover', TEXT],
  ['text-muted', 'background', TEXT],
  ['text-muted', 'surface', TEXT],
  ['danger', 'background', TEXT],
  ['danger', 'surface', TEXT],
  ['button-text', 'button', TEXT],
  ['button-text', 'button-hover', TEXT],
  ['button-danger-text', 'button-danger', TEXT],
  ['button-danger-text', 'button-danger-hover', TEXT],
  ['focus', 'background', SHAPE],
  ['focus', 'surface', SHAPE],
  ['field-border', 'surface', SHAPE],
  ['field-border', 'background', SHAPE],
  ['control', 'background', SHAPE],
  ['control-active', 'background', SHAPE],
  ['control-thumb', 'control', SHAPE],
  ['control-thumb', 'control-active', SHAPE],
];

function colorsOf(theme: string) {
  const block = tokensCss.split(`[data-theme='${theme}'] {`)[1]?.split('}')[0] ?? '';
  return new Map(
    [...block.matchAll(/--color-([\w-]+): (#\w+);/g)].map(([, name = '', hex = '']) => [name, hex]),
  );
}

function luminance(hex = '') {
  const digits = hex.length === 4 ? hex.replace(/\w/g, '$&$&') : hex;
  const [red = NaN, green = NaN, blue = NaN] = [1, 3, 5]
    .map((start) => parseInt(digits.slice(start, start + 2), 16) / 255)
    .map((part) => (part <= 0.04045 ? part / 12.92 : ((part + 0.055) / 1.055) ** 2.4));
  return 0.2126 * red + 0.7152 * green + 0.0722 * blue;
}

function contrast(first?: string, second?: string) {
  const [dark = NaN, light = NaN] = [luminance(first), luminance(second)].sort((a, b) => a - b);
  return (light + 0.05) / (dark + 0.05);
}

test.each(['day', 'night'])('AC22_colorsHaveEnoughContrastIn %s mode', (theme) => {
  const colors = colorsOf(theme);

  for (const [foreground, background, lowest] of PAIRS) {
    const ratio = contrast(colors.get(foreground), colors.get(background));
    expect(ratio, `${foreground} on ${background}`).toBeGreaterThanOrEqual(lowest);
  }
});
