import { useId } from 'react';
import { Link } from 'react-router';
import { Button } from '../components/Button';
import { HiddenText } from '../components/HiddenText';
import { Icon } from '../components/Icon';
import { Logo } from './Logo';
import styles from './SiteHeader.module.css';
import { SiteMenu } from './SiteMenu';
import { useSiteMenu } from './useSiteMenu';

/** The NCM header (spec A2B.1 AC1, AC2). It is dark in both modes, so it has the colors of Night mode. */
export function SiteHeader() {
  const { isOpen, toggle, close, buttonRef } = useSiteMenu();
  const menuId = useId();

  return (
    <header className={styles.header} data-theme="night">
      <Link to="/" className={styles.logo}>
        <Logo />
      </Link>
      <div className={styles.menuButton}>
        <Button
          ref={buttonRef}
          variant="secondary"
          aria-expanded={isOpen}
          aria-controls={menuId}
          onClick={toggle}
        >
          <Icon name="menu" />
          <HiddenText>Menu</HiddenText>
        </Button>
      </div>
      <div id={menuId} className={[styles.menu, isOpen && styles.open].filter(Boolean).join(' ')}>
        <SiteMenu onChoose={close} />
      </div>
    </header>
  );
}
