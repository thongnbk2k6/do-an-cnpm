import checkIcon from '../../assets/icons/badge-check.svg';
import alertIcon from '../../assets/icons/badge-alert.svg';
import xIcon from '../../assets/icons/badge-x.svg';
import styles from './Badge.module.css';

const ICONS = { success: checkIcon, warning: alertIcon, error: xIcon };

/** Figma "Badge": success = OK, warning = cảnh báo, error = lỗi chặn, neutral = trạng thái thường. */
export default function Badge({ tone = 'neutral', icon = tone !== 'neutral', children }) {
  return (
    <span className={`${styles.badge} ${styles[tone]}`}>
      {icon && ICONS[tone] && <img src={ICONS[tone]} alt="" width="14" height="14" />}
      {children}
    </span>
  );
}
