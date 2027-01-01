import { existsSync, readFileSync } from 'node:fs';
import { setTimeout as wait } from 'node:timers/promises';

/** Linux's list of IPv6 addresses. Elsewhere Docker's network is inside a virtual machine. */
const ADDRESSES = '/proc/net/if_inet6';
const TENTATIVE = 0x40;
const TIME_LIMIT = 15_000;

/**
 * Each new container gives the computer a network interface, and Linux checks for a second or two
 * that its address is unique. When that ends, Chromium sees a changed network and aborts every open
 * request with ERR_NETWORK_CHANGED. So the tests must not start before.
 */
export async function waitForSettledNetwork() {
  const deadline = Date.now() + TIME_LIMIT;
  let unsettled = interfacesBeingChecked();
  while (unsettled.length > 0) {
    if (Date.now() > deadline) {
      throw new Error(`Linux still checks the addresses of ${unsettled.join(', ')}.`);
    }
    await wait(50);
    unsettled = interfacesBeingChecked();
  }
}

/** Each line: address, interface number, prefix length, scope, flags (all hexadecimal), name. */
function interfacesBeingChecked() {
  if (!existsSync(ADDRESSES)) return [];
  return readFileSync(ADDRESSES, 'utf8')
    .split('\n')
    .map((line) => line.trim().split(/\s+/))
    .filter(([, , , , flags]) => flags && parseInt(flags, 16) & TENTATIVE)
    .map((columns) => columns[5]);
}
