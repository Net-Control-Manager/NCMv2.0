/** The states of an email in the log, by their name in the API. */
export const EMAIL_STATUSES: Record<string, string> = {
  PENDING: 'Not sent yet',
  SENT: 'Sent',
  FAILED: 'Failed',
};
