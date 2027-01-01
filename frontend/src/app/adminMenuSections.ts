interface AdminMenuEntry {
  label: string;
  /** Missing until the page exists. */
  path?: string;
}

export interface AdminMenuSection {
  title?: string;
  subtitle?: string;
  entries: AdminMenuEntry[];
}

/** The pages of the admin portal (spec A2.7 §3.1). */
export const ADMIN_MENU_SECTIONS: AdminMenuSection[] = [
  { entries: [{ label: 'Dashboard', path: '/admin' }] },
  {
    title: 'NCM Management',
    entries: [
      { label: 'Users', path: '/admin/users' },
      { label: 'Stations', path: '/admin/stations' },
      { label: 'Groups', path: '/admin/groups' },
      { label: 'System POIs' },
    ],
  },
  {
    title: 'System Status',
    subtitle: 'System Logs',
    entries: [
      { label: 'System Activities', path: '/admin/logs/system' },
      { label: 'Emails', path: '/admin/logs/email' },
      { label: 'Errors', path: '/admin/logs/error' },
      { label: 'Admin Actions', path: '/admin/logs/admin-actions' },
    ],
  },
  {
    title: 'NCM Configuration',
    entries: [
      { label: 'Email Templates', path: '/admin/config/emails' },
      { label: 'Admin Users', path: '/admin/config/users' },
      { label: 'External Service Keys', path: '/admin/config/keys' },
    ],
  },
];
