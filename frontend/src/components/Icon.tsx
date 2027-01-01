import styles from './Icon.module.css';
import { ICON_SHAPES } from './iconShapes';

interface IconProps {
  name: keyof typeof ICON_SHAPES;
  size?: 'small' | 'medium' | 'large';
}

/** Only decoration: the text or the label beside it says the same. */
export function Icon({ name, size = 'small' }: IconProps) {
  const { width, path } = ICON_SHAPES[name];

  return (
    <svg
      className={[styles.icon, styles[size]].join(' ')}
      viewBox={`0 0 ${width.toString()} 512`}
      aria-hidden="true"
    >
      <path d={path} />
    </svg>
  );
}
