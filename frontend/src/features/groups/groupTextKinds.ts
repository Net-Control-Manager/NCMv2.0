import {
  changeClosing,
  changePreamble,
  createClosing,
  createPreamble,
  deleteClosing,
  deletePreamble,
  getClosings,
  getPreambles,
} from '../../api';
import { closingColumns, preambleColumns } from './groupTextColumns';

/** What differs between the two kinds of text that a Group saves for its nets (spec A3.5). */
export const PREAMBLE = {
  name: 'Preamble',
  list: 'Preambles',
  purpose: 'The Net Control Operator reads it at the start of a net.',
  columnsFor: preambleColumns,
  getAll: getPreambles,
  create: createPreamble,
  change: changePreamble,
  remove: deletePreamble,
} as const;

export const CLOSING = {
  name: 'Closing',
  list: 'Closings',
  purpose: 'The Net Control Operator reads it at the end of a net.',
  columnsFor: closingColumns,
  getAll: getClosings,
  create: createClosing,
  change: changeClosing,
  remove: deleteClosing,
} as const;

export type GroupTextKind = typeof PREAMBLE | typeof CLOSING;
