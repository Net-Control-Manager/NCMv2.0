import { forgetPrivateValues } from './privateValues';
import { waitForSettledNetwork } from './settledNetwork';
import { compose } from './stack';

/** Starts NCM with an empty database, and returns what removes it again after the tests. */
export default async function startEmptyStack() {
  forgetPrivateValues();
  // An interrupted run leaves its stack behind.
  removeStack();
  try {
    compose('up', '--detach', '--build', '--wait');
    await waitForSettledNetwork();
  } catch (error) {
    compose('logs', '--no-color');
    removeStack();
    throw error;
  }
  return removeStack;
}

function removeStack() {
  compose('down', '--volumes');
}
