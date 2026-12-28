import { z } from 'zod';

/**
 * Zod speeds itself up with generated code, which our Content-Security-Policy blocks and the
 * browser reports as an error. Import this before anything that creates a schema.
 */
z.config({ jitless: true });
