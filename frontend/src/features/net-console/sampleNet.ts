import type { NetPermissionLevel } from './netPermissionLevels';

/**
 * All made-up data of the Net Console at `/nets/sample` (spec A2B.1 §5, decision 5). M.A4 replaces
 * it with the net from the API.
 */

/** The ID of the notice that says so. Controls that don't work yet name it as the reason. */
export const SAMPLE_NOTICE_ID = 'sample-notice';

export const SAMPLE_NET = {
  number: 10_000,
  name: 'NCM Development Chat (2025-11-02 @ 13:42 CDT)',
};

/** A Station's part in the net. The values of its role, mode, status and traffic come with M.A4. */
export interface NetEntry {
  id: number;
  role: string;
  mode: string;
  status: string;
  traffic: string;
  callsign: string;
  firstName: string;
  lastName: string;
  timeIn: string;
  /** Only once the Station has left the net. */
  timeOut?: string;
}

export const SAMPLE_ENTRIES: NetEntry[] = [
  {
    id: 1,
    role: 'PRIMARY',
    mode: 'VOICE',
    status: 'IN',
    traffic: 'ROUTINE',
    callsign: 'N0AAA',
    firstName: 'Alex',
    lastName: 'Sample',
    timeIn: '2025-11-02T13:42:10-06:00',
  },
  {
    id: 2,
    role: 'SECOND',
    mode: 'VOICE',
    status: 'IN',
    traffic: 'ROUTINE',
    callsign: 'N0BBB',
    firstName: 'Blair',
    lastName: 'Example',
    timeIn: '2025-11-02T13:43:02-06:00',
  },
  {
    id: 3,
    role: 'LOGGER',
    mode: 'ONLINE',
    status: 'IN',
    traffic: 'COMMENT',
    callsign: 'N0CCC',
    firstName: 'Casey',
    lastName: 'Testcase',
    timeIn: '2025-11-02T13:43:40-06:00',
  },
  {
    id: 4,
    role: 'RELAY',
    mode: 'HT',
    status: 'BRB',
    traffic: 'STANDBY',
    callsign: 'N0DDD',
    firstName: 'Drew',
    lastName: 'Placeholder',
    timeIn: '2025-11-02T13:45:15-06:00',
  },
  {
    id: 5,
    role: 'EM',
    mode: 'MOBILE',
    status: 'ENROUTE',
    traffic: 'PRIORITY',
    callsign: 'N0EEE',
    firstName: 'Emery',
    lastName: 'Mockup',
    timeIn: '2025-11-02T13:46:31-06:00',
  },
  {
    id: 6,
    role: 'PIO',
    mode: 'DMR',
    status: 'ASSIGNED',
    traffic: 'BULLETIN',
    callsign: 'N0FFF',
    firstName: 'Finley',
    lastName: 'Demo',
    timeIn: '2025-11-02T13:48:05-06:00',
  },
  {
    id: 7,
    role: 'LSN',
    mode: 'ECHOLINK',
    status: 'OUT',
    traffic: 'ROUTINE',
    callsign: 'N0GGG',
    firstName: 'Gray',
    lastName: 'Specimen',
    timeIn: '2025-11-02T13:49:22-06:00',
    timeOut: '2025-11-02T14:05:47-06:00',
  },
  {
    id: 8,
    role: 'TL',
    mode: 'PORTABLE',
    status: 'ARRIVED',
    traffic: 'TRAFFIC',
    callsign: 'N0HHH',
    firstName: 'Harper',
    lastName: 'Dummy',
    timeIn: '2025-11-02T13:51:08-06:00',
  },
  {
    id: 9,
    role: 'SEC',
    mode: 'DIGITAL',
    status: 'LEAVE',
    traffic: 'REQUEST',
    callsign: 'N0JJJ',
    firstName: 'Jordan',
    lastName: 'Fixture',
    timeIn: '2025-11-02T13:52:59-06:00',
  },
  {
    id: 10,
    role: 'CAPTAIN',
    mode: 'FM',
    status: 'MISSING',
    traffic: 'EMERGENCY',
    callsign: 'N0KKK',
    firstName: 'Kai',
    lastName: 'Longerlastname-Prototype',
    timeIn: '2025-11-02T13:55:30-06:00',
  },
];

export interface NetTimelineEntry {
  id: number;
  enteredAt: string;
  /** Who wrote the entry. */
  actorCallsign: string;
  /** Which Station it is about. */
  stationCallsign?: string;
  remarks: string;
}

export const SAMPLE_TIMELINE: NetTimelineEntry[] = [
  {
    id: 1,
    enteredAt: '2025-11-02T13:42:10-06:00',
    actorCallsign: 'N0AAA',
    stationCallsign: 'N0AAA',
    remarks: 'Net opened',
  },
  {
    id: 2,
    enteredAt: '2025-11-02T13:43:02-06:00',
    actorCallsign: 'N0CCC',
    stationCallsign: 'N0BBB',
    remarks: 'Checked in as SECOND',
  },
  {
    id: 3,
    enteredAt: '2025-11-02T13:45:15-06:00',
    actorCallsign: 'N0CCC',
    stationCallsign: 'N0DDD',
    remarks: 'Checked in, relaying for the north side',
  },
  {
    id: 4,
    enteredAt: '2025-11-02T13:46:31-06:00',
    actorCallsign: 'N0CCC',
    stationCallsign: 'N0EEE',
    remarks: 'Status changed to ENROUTE',
  },
  {
    id: 5,
    enteredAt: '2025-11-02T13:51:08-06:00',
    actorCallsign: 'N0BBB',
    stationCallsign: 'N0HHH',
    remarks: 'Arrived at staging area',
  },
  {
    id: 6,
    enteredAt: '2025-11-02T13:55:30-06:00',
    actorCallsign: 'N0AAA',
    stationCallsign: 'N0KKK',
    remarks:
      'No response after three calls. Status changed to MISSING and a welfare check was requested.',
  },
  {
    id: 7,
    enteredAt: '2025-11-02T14:01:12-06:00',
    actorCallsign: 'N0CCC',
    remarks: 'Announcement sent',
  },
  {
    id: 8,
    enteredAt: '2025-11-02T14:05:47-06:00',
    actorCallsign: 'N0CCC',
    stationCallsign: 'N0GGG',
    remarks: 'Checked out',
  },
];

/** Who may change what in the net: a role, or a single Station. */
export interface NetPermission {
  id: number;
  /** Everyone with this role has the permission. */
  role?: string;
  stations: { callsign: string; name: string }[];
  level: NetPermissionLevel;
}

/** The Stations with the roles that always have full control. */
export const SAMPLE_PRIVILEGED_ROLES: NetPermission[] = [
  { id: 1, role: 'PRM', stations: [{ callsign: 'N0AAA', name: 'Alex Sample' }], level: 'full' },
  { id: 2, role: '2nd', stations: [{ callsign: 'N0BBB', name: 'Blair Example' }], level: 'full' },
  {
    id: 3,
    role: 'LOG',
    stations: [
      { callsign: 'N0CCC', name: 'Casey Testcase' },
      { callsign: 'N0LLL', name: 'Logan Fictional' },
    ],
    level: 'full',
  },
];

export const SAMPLE_OTHER_ROLES: NetPermission[] = [
  { id: 4, role: 'LSN', stations: [{ callsign: 'N0GGG', name: 'Gray Specimen' }], level: 'view' },
  { id: 5, role: 'EM', stations: [{ callsign: 'N0EEE', name: 'Emery Mockup' }], level: 'view' },
];

export const SAMPLE_ADDITIONAL_OPERATORS: NetPermission[] = [
  { id: 6, stations: [{ callsign: 'N0MMM', name: 'Morgan Invented' }], level: 'editNet' },
];

/** The visitor's callsign. Nobody is signed in to the sample net. */
export const SAMPLE_OWN_CALLSIGN = 'N0AAA';
