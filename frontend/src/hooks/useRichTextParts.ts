import { useQuery } from '@tanstack/react-query';

/** Loads the code of the editor when something on the page needs it. It is too large to come with every page. */
export function useRichTextParts() {
  return useQuery({
    queryKey: ['rich-text-parts'],
    queryFn: () => import('../components/richTextParts'),
    staleTime: Infinity,
    gcTime: Infinity,
  });
}
