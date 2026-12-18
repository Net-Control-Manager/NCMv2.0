import { readdirSync } from 'node:fs';
import { join } from 'node:path';
import js from '@eslint/js';
import prettier from 'eslint-config-prettier';
import { createNodeResolver, importX } from 'eslint-plugin-import-x';
import reactHooks from 'eslint-plugin-react-hooks';
import { defineConfig } from 'eslint/config';
import tseslint from 'typescript-eslint';

// Paths start from this folder, so the config works from any working directory (e.g. an editor
// running ESLint from the repository root).
const frontendDir = import.meta.dirname;

// One zone per feature: it may import anything under features/ only from its own folder.
const featureZones = readdirSync(join(frontendDir, 'src/features')).map((feature) => ({
  target: `./src/features/${feature}`,
  from: './src/features',
  except: [`./${feature}`],
  message: 'A feature never imports another feature (ARCHITECTURE §9.1).',
}));

export default defineConfig(
  {
    basePath: frontendDir,
    ignores: ['dist', 'target', 'src/api', 'playwright-report', 'test-results'],
  },
  js.configs.recommended,
  tseslint.configs.strictTypeChecked,
  reactHooks.configs.flat.recommended,
  {
    languageOptions: {
      parserOptions: { projectService: true, tsconfigRootDir: frontendDir },
    },
    plugins: { 'import-x': importX },
    settings: {
      'import-x/resolver-next': [createNodeResolver({ extensions: ['.ts', '.tsx', '.js'] })],
    },
    rules: {
      'import-x/no-restricted-paths': ['error', { basePath: frontendDir, zones: featureZones }],
    },
  },
  prettier,
);
