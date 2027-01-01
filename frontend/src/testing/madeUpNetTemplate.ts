import type { NetTemplateResponse, RollCallResponse } from '../api';

export function madeUpNetTemplate(changes: Partial<NetTemplateResponse> = {}): NetTemplateResponse {
  return {
    id: '1b0e7a52-94a2-4a55-9a4c-2f2f9a5f0b11',
    name: 'Monday Net',
    defaultNetName: '{group} on {date}',
    netType: { id: 'weekly', name: 'Weekly', isRemoved: false },
    bands: [
      { id: '2m', name: '2m', isRemoved: false },
      { id: '70cm', name: '70cm', isRemoved: false },
    ],
    frequencies: [
      {
        band: { id: '2m', name: '2m', isRemoved: false },
        frequency: '146.520 MHz',
        backupFrequency: '147.000 MHz',
      },
      { band: { id: '70cm', name: '70cm', isRemoved: false }, frequency: '443.125 MHz' },
    ],
    rollCallId: 'officers',
    version: 3,
    ...changes,
  };
}

export function madeUpRollCall(changes: Partial<RollCallResponse> = {}): RollCallResponse {
  return {
    id: 'officers',
    name: 'Officers',
    callsigns: ['N0AAA', 'N0BBB'],
    version: 2,
    ...changes,
  };
}
