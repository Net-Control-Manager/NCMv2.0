import { PORTAL_QUERY_KEY } from '../../lib/portalQueries';

/** The list of templates, loaded again after a change. */
export const EMAIL_TEMPLATES_QUERY_KEY = [...PORTAL_QUERY_KEY, 'email-templates'];

/**
 * For what an Admin edits. It is loaded again each time the editor opens, but never while it is
 * open: the text in the editor and the version it is based on must stay together, or saving could
 * overwrite someone else's change (spec A2.7 AC26).
 */
export const EDITED_QUERY = { staleTime: Infinity, gcTime: 0 };
