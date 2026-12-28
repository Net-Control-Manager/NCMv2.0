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
