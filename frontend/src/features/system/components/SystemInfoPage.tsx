import { useSystemInfo } from '../hooks/useSystemInfo';

export function SystemInfoPage() {
  const { data: systemInfo, isError } = useSystemInfo();

  return (
    <main>
      <h1>NCM</h1>
      {systemInfo && <p>Version {systemInfo.version}</p>}
      {isError && <p role="alert">The version could not be loaded.</p>}
    </main>
  );
}
