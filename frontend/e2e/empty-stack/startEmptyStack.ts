import { forgetPrivateValues } from './privateValues';
import { compose } from './stack';

/** Starts NCM with an empty database, and returns what removes it again after the tests. */
export default function startEmptyStack() {
  forgetPrivateValues();
  // An interrupted run leaves its stack behind.
  removeStack();
  try {
    compose('up', '--detach', '--build', '--wait');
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
