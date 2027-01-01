import styles from './Logo.module.css';
// As its own file: our Content-Security-Policy blocks pictures inside the code.
import logo from './ncmLogo.png?no-inline';

export function Logo() {
  return <img src={logo} alt="NCM" className={styles.logo} />;
}
