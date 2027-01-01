import { createContext, useContext, useEffect, useId } from 'react';

/** Who on the page has something unsaved. `UnsavedWorkGuard` provides it. */
export interface UnsavedWork {
  mark: (id: string, isUnsaved: boolean) => void;
  /** Whether going to this path would lose something. */
  wouldBeLost: (nextPath?: string) => boolean;
  /** So that the page can be left without a question, such as after the Group is deleted. */
  forgetAll: () => void;
}

export const UnsavedWorkContext = createContext<UnsavedWork | undefined>(undefined);

/** For use below an `UnsavedWorkGuard`. */
export function useUnsavedWorkOfPage() {
  const unsavedWork = useContext(UnsavedWorkContext);
  if (!unsavedWork) throw new Error('There is no UnsavedWorkGuard around this');
  return unsavedWork;
}

/** Tells the page whether this part of it has something that would be lost. */
export function useUnsavedWork(isUnsaved: boolean) {
  const id = useId();
  const { mark } = useUnsavedWorkOfPage();

  useEffect(() => {
    mark(id, isUnsaved);
    return () => {
      mark(id, false);
    };
  }, [id, isUnsaved, mark]);
}
