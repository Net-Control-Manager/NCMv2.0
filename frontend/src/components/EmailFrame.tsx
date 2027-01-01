import { useEmailFrame } from '../hooks/useEmailFrame';
import styles from './EmailFrame.module.css';

interface EmailFrameProps {
  title: string;
  /** Without it, the last email stays. */
  html: string | undefined;
}

/**
 * The only way to show an email's HTML. The page in the frame comes with rules of its own from
 * nginx, so the email can't run scripts, load anything or reach NCM (spec A2.7 AC27).
 */
export function EmailFrame({ title, html }: EmailFrameProps) {
  const { frameRef, showEmail } = useEmailFrame(html);

  return (
    <iframe
      ref={frameRef}
      title={title}
      src="/email-frame.html"
      sandbox="allow-scripts"
      onLoad={showEmail}
      className={styles.frame}
    />
  );
}
