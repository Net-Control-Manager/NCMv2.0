import { useLocation } from 'react-router';
import { useNetSection } from '../hooks/useNetSection';
import { NET_SECTIONS } from '../netSections';
import { NetAction } from './NetAction';
import styles from './NetActionList.module.css';

/** Real links, so each section has an address and Back works. */
export function NetSectionLinks() {
  const { search } = useLocation();
  const currentSection = useNetSection();

  return (
    <nav aria-label="Sections of the net">
      <ul className={styles.list}>
        {NET_SECTIONS.map(({ id, label, icon }) => (
          <NetAction
            key={id}
            icon={icon}
            label={label}
            to={{ search, hash: id }}
            isCurrent={id === currentSection}
          />
        ))}
      </ul>
    </nav>
  );
}
