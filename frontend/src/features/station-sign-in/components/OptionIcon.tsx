import styles from './OptionIcon.module.css';

const SHAPES = {
  /** An identity card: its header, and below it a person and lines of text cut out of the card. */
  card: 'M4 8h40a2 2 0 0 1 2 2v3H2v-3a2 2 0 0 1 2-2ZM2 16h44v22a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2ZM16 19a4 4 0 1 0 0 8 4 4 0 0 0 0-8ZM8 36h16a6 6 0 0 0-6-6h-4a6 6 0 0 0-6 6ZM29 21v3h12v-3ZM29 28v3h12v-3Z',
  /** A person, with a lock in front. */
  account:
    'M20 4a10 10 0 1 0 0 20 10 10 0 0 0 0-20ZM4 44a16 16 0 0 1 24-14v14ZM34 32v-3a5 5 0 0 1 10 0v3h1a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H33a1 1 0 0 1-1-1V33a1 1 0 0 1 1-1ZM37 32h4v-3a2 2 0 0 0-4 0Z',
};

/** Only decoration: the title below says the same. */
export function OptionIcon({ shape }: { shape: keyof typeof SHAPES }) {
  return (
    <svg className={styles.icon} viewBox="0 0 48 48" aria-hidden="true">
      <path fillRule="evenodd" d={SHAPES[shape]} />
    </svg>
  );
}
