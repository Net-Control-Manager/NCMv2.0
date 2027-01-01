import styles from './HomeBanner.module.css';

export function HomeBanner() {
  return (
    <div className={styles.banner}>
      <div className={styles.text}>
        <h1 className={styles.title}>Welcome to Net Control Manager 2.0</h1>
        <p>
          Net Control Manager (NCM) is a web-based logging software for amateur radio operations,
          started by Keith Kaiser (WA0TJT SK), and actively maintained by a team of volunteers from
          the Kansas City, MO area.
        </p>
        <p>
          For active updates & community information,{' '}
          <a
            href="https://groups.io/g/NCM/topics"
            target="_blank"
            rel="noopener noreferrer"
            className={styles.link}
          >
            join our Groups.IO page HERE
          </a>
          !
        </p>
      </div>
    </div>
  );
}
