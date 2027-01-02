/** Starts the key of every query with personal data in the portal: they are removed at logout. */
export const PORTAL_QUERY_KEY = ['portal'];

/**
 * For the queries of the log pages (spec A2.7 AC24). They pause while the browser tab is hidden.
 * Every request keeps the Admin's session alive, up to its limit of 8 hours. So never use this on
 * another page.
 */
export const LIVE_REFRESH = { refetchInterval: 10_000, refetchIntervalInBackground: false };

/** Everything about Groups in the portal. The Groups of a User have another key, so they never mix. */
export const ADMIN_GROUPS_QUERY_KEY = [...PORTAL_QUERY_KEY, 'groups'];
