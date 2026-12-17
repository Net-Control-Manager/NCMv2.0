import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { App } from './app/App';
import { applyTheme, readSavedTheme } from './app/theme/theme';
import './app/theme/tokens.css';
import './app/theme/base.css';

const root = document.getElementById('root');
if (!root) {
  throw new Error('index.html has no #root element.');
}

// Before the first render, so a Night mode user never sees a flash of Day mode.
applyTheme(readSavedTheme());

createRoot(root).render(
  <StrictMode>
    <App />
  </StrictMode>,
);
