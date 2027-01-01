import { createContext, useContext, useEffect, useId } from 'react';
import type { Blocker } from 'react-router';

/** Who on the page has something unsaved. `UnsavedWorkGuard` provides it. */
export interface UnsavedWork {
  mark: (id: string, isUnsaved: boolean) => void;
  /** Whether going to this path would lose something of the page itself. */
  wouldBeLost: (nextPath?: string) => boolean;
  /** So that the page can be left without a question, such as after the Group is deleted. */
  forgetAll: () => void;
  /**
   * For `useCloseQuestion` only. From now on the open dialog is asked first when someone leaves.
   * Returns what ends that.
   */
  putDialogFirst: (isStopping: IsStopping) => () => void;
  /** Set while someone tries to leave and the open dialog has to answer. */
  dialogBlocker: Blocker | undefined;
}

/** Whether to stop someone who goes to this path, or who closes the tab if there is none. */
export type IsStopping = (nextPath?: string) => boolean;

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
