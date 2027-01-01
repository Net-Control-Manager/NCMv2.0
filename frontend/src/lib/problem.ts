import { z } from 'zod';

const problemSchema = z.object({
  code: z.string(),
  detail: z.string().optional(),
  fieldErrors: z.array(z.object({ field: z.string(), message: z.string() })).optional(),
});

export type Problem = z.infer<typeof problemSchema>;

/** The Problem Details of a refused request, or undefined if the API gave no answer of its own. */
export function readProblem(error: unknown): Problem | undefined {
  return problemSchema.safeParse(error).data;
}

const NO_ANSWER = 'NCM could not be reached. Try again in a moment.';

export function problemText(error: unknown) {
  return readProblem(error)?.detail ?? NO_ANSWER;
}

/** Whether someone else changed it first, so nothing was saved. */
export function isConflict(error: unknown) {
  return readProblem(error)?.code === 'CONFLICT';
}

/** Says what a conflict means on this page. Other errors stay as they are. */
export function explainConflict(error: unknown, detail: string): unknown {
  return isConflict(error) ? { ...readProblem(error), detail } : error;
}
