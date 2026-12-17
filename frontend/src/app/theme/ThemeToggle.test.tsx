import { fireEvent, render, screen } from '@testing-library/react';
import { beforeEach, expect, test } from 'vitest';
import { applyTheme, readSavedTheme } from './theme';
import { ThemeToggle } from './ThemeToggle';

beforeEach(() => {
  localStorage.clear();
  applyTheme(readSavedTheme());
});

function nightSwitch() {
  return screen.getByRole('switch', { name: 'Night mode' });
}

test('the first visit is in Day mode', () => {
  render(<ThemeToggle />);

  expect(document.documentElement).toHaveAttribute('data-theme', 'day');
  expect(nightSwitch()).not.toBeChecked();
});

test('AC10_clickingTheToggleSwitchesTheTheme', () => {
  render(<ThemeToggle />);

  fireEvent.click(nightSwitch());
  expect(document.documentElement).toHaveAttribute('data-theme', 'night');

  fireEvent.click(nightSwitch());
  expect(document.documentElement).toHaveAttribute('data-theme', 'day');
});

test('AC10_reloadingKeepsTheChoice', () => {
  const firstVisit = render(<ThemeToggle />);
  fireEvent.click(nightSwitch());
  firstVisit.unmount();

  applyTheme(readSavedTheme());
  render(<ThemeToggle />);

  expect(document.documentElement).toHaveAttribute('data-theme', 'night');
  expect(nightSwitch()).toBeChecked();
});
