import { matchPath } from 'react-router';

/** The pages that links in emails open, as in `LinkPurpose` of the backend. */
const LINK_PAGES = [
  '/signup/confirm',
  '/password-reset/confirm',
  '/account/confirm-email',
  '/admin/invitation',
  '/admin/confirm-email',
];

/** Only in memory: the token gives access to an account, so it is never stored. */
let linkToken = '';

/**
 * Takes the token of an emailed link out of the address. Call it before the router is created, so
 * the token is never in an address that the router knows, also if the page can't be loaded.
 */
export function takeLinkTokenFromAddress() {
  const { pathname, search, hash } = window.location;
  if (!hash || !LINK_PAGES.some((page) => matchPath(page, pathname))) return;
  linkToken = hash.slice(1);
  window.history.replaceState(window.history.state, '', pathname + search);
}

export function readLinkToken() {
  return linkToken;
}

export function forgetLinkToken() {
  linkToken = '';
}
