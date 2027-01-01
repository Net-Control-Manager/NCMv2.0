import { spawnSync, type StdioOptions } from 'node:child_process';
import { join } from 'node:path';
import './firstAdmin';

const REPOSITORY = join(import.meta.dirname, '../../..');

/** Never the name of the development project (`ncm`): this one's database is deleted. */
const PROJECT = 'ncm-setup-test';

/** Shows what the command prints. */
export function compose(...command: string[]) {
  run(command, 'inherit');
}

/** What the containers have written to their logs so far. */
export function readLogs() {
  return run(['logs', '--no-color'], 'pipe');
}

/** Runs SQL as the database's administrator, and returns the rows. An error is only logged. */
export function runSql(sql: string) {
  const psql = ['psql', '-U', 'postgres', '--tuples-only', '--no-align', 'ncm'];
  return run(['exec', '--no-TTY', 'postgres', ...psql], 'pipe', sql);
}

function run(command: string[], stdio: StdioOptions, input?: string) {
  const files = ['docker-compose.yml', 'docker-compose.setup-test.yml'];
  const { status, error, stdout } = spawnSync(
    'docker',
    ['compose', '--project-name', PROJECT, ...files.flatMap((file) => ['-f', file]), ...command],
    { cwd: REPOSITORY, stdio, input, encoding: 'utf8', maxBuffer: 100 * 1024 * 1024 },
  );
  if (error) throw error;
  if (status !== 0) throw new Error(`docker compose ${command.join(' ')} failed.`);
  return stdout;
}
