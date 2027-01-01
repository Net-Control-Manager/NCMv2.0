import type { ExternalServiceKeyStatusResponse } from '../api';

/** What the keys and settings of external services are called. */
export const SERVICE_KEY_TITLES: Record<ExternalServiceKeyStatusResponse['name'], string> = {
  SMTP2GO_API_KEY: 'SMTP2Go API key',
  SMTP2GO_SENDER_ADDRESS: 'SMTP2Go sender address',
  TOMTOM_API_KEY: 'TomTom API key',
  WHAT3WORDS_API_KEY: 'what3words API key',
};
