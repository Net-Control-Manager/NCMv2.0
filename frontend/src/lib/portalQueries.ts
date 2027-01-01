/** Starts the key of every query with personal data in the portal: they are removed at logout. */
export const PORTAL_QUERY_KEY = ['portal'];

/**
 * For the queries of the log pages (spec A2.7 AC24). They pause while the browser tab is hidden.
 * Every request keeps the Admin's session alive, up to its limit of 8 hours. So never use this on
 * another page.
 */
export const LIVE_REFRESH = { refetchInterval: 10_000, refetchIntervalInBackground: false };
