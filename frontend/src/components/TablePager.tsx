import type { PageMetadata } from '../api';
import { Button } from './Button';
import styles from './TablePager.module.css';

interface TablePagerProps {
  /** Undefined until the first page is loaded. */
  page: PageMetadata | undefined;
  isLoading: boolean;
  onChange: (page: number) => void;
}

/** How many entries a list has, and the buttons to its other pages. */
export function TablePager({ page, isLoading, onChange }: TablePagerProps) {
  return (
    <div className={styles.pager}>
      {/* Always there, so a screen reader tells what a search found. */}
      <p role="status" className={styles.status}>
        {isLoading && 'Loading…'}
        {page && describe(page)}
      </p>
      {page && (page.totalPages > 1 || page.number > 0) && (
        <>
          <Button
            variant="secondary"
            disabled={page.number === 0}
            onClick={() => {
              // The list can have become shorter than this page.
              onChange(Math.min(page.number, page.totalPages) - 1);
            }}
          >
            Previous
          </Button>
          <Button
            variant="secondary"
            disabled={page.number + 1 >= page.totalPages}
            onClick={() => {
              onChange(page.number + 1);
            }}
          >
            Next
          </Button>
        </>
      )}
    </div>
  );
}

function describe({ totalElements, totalPages, number }: PageMetadata) {
  if (totalElements === 0) return 'Nothing found.';
  const entries = totalElements === 1 ? '1 entry' : `${totalElements.toString()} entries`;
  if (totalPages === 1) return entries;
  return `${entries}, page ${(number + 1).toString()} of ${totalPages.toString()}`;
}
