import type { ColumnSort } from '@tanstack/react-table';
import { useState } from 'react';

/**
 * Which part of a list a `ListTable` shows. Never in the address of the page: a filter can hold an
 * email address or a callsign, and nginx and the browser's history keep addresses (decision 0004).
 */
export function useTableState<Filters extends object>(
  initialSort: ColumnSort,
  initialFilters: Filters,
) {
  const [page, setPage] = useState(0);
  const [sort, setSort] = useState(initialSort);
  const [filters, setFilters] = useState(initialFilters);

  return {
    page,
    sort,
    filters,
    setPage,
    changeSort: (newSort: ColumnSort) => {
      setSort(newSort);
      setPage(0);
    },
    changeFilters: (changes: Partial<Filters>) => {
      setFilters((current) => ({ ...current, ...changes }));
      setPage(0);
    },
    /** For the query of a search request. The filters belong in its body. */
    pageQuery: { page, sort: [`${sort.id},${sort.desc ? 'desc' : 'asc'}`] },
  };
}
