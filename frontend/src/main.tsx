import './lib/zodWithoutEval';
import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { client } from './api/client.gen';
import { App } from './app/App';
import { applyTheme, readSavedTheme } from './app/theme/theme';
import { sendCsrfToken } from './lib/csrf';
import { explainRateLimit } from './lib/rateLimit';
import './app/theme/tokens.css';
import './app/theme/base.css';

const root = document.getElementById('root');
if (!root) {
  throw new Error('index.html has no #root element.');
}

// Before the first render, so a Night mode user never sees a flash of Day mode.
applyTheme(readSavedTheme());

sendCsrfToken(client);
explainRateLimit(client);

createRoot(root).render(
  <StrictMode>
    <App />
  </StrictMode>,
);
