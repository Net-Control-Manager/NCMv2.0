import { ButtonLink } from '../../../components/ButtonLink';
import { ErrorMessage } from '../../../components/ErrorMessage';
import { useSession } from '../../../hooks/useSession';
import { useSystemInfo } from '../../../hooks/useSystemInfo';
import { HomeBanner } from './HomeBanner';
import styles from './HomePage.module.css';
import { HomeTiles } from './HomeTiles';

/** The first page of NCM, after design/home.html (spec A2B.1 AC5). */
export function HomePage() {
  const { data: session } = useSession();
  const { data: systemInfo, isError } = useSystemInfo();

  return (
    <main>
      <HomeBanner />
      <div className={styles.content}>
        <HomeTiles />
        {session?.visitor === 'GUEST' && (
          <ButtonLink to="/signup" variant="secondary">
            Sign up
          </ButtonLink>
        )}
        {systemInfo && <p className={styles.version}>Version {systemInfo.version}</p>}
        {isError && <ErrorMessage>The version could not be loaded.</ErrorMessage>}
      </div>
    </main>
  );
}
