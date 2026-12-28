import { spawnSync } from 'node:child_process';
import { join } from 'node:path';
import './firstAdmin';

const REPOSITORY = join(import.meta.dirname, '../../..');

/** Never the name of the development project (`ncm`): this one's database is deleted. */
const PROJECT = 'ncm-setup-test';

/** Starts NCM with an empty database, and returns what removes it again after the tests. */
export default function startEmptyStack() {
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

function compose(...command: string[]) {
  const files = ['docker-compose.yml', 'docker-compose.setup-test.yml'];
  const { status, error } = spawnSync(
    'docker',
    ['compose', '--project-name', PROJECT, ...files.flatMap((file) => ['-f', file]), ...command],
    { cwd: REPOSITORY, stdio: 'inherit' },
  );
  if (error) throw error;
  if (status !== 0) throw new Error(`docker compose ${command.join(' ')} failed.`);
}
