import { Fragment } from 'react';
import { Link } from 'react-router-dom';
import styles from './Breadcrumb.module.css';

/** items: [{ label, to? }] — mục cuối là trang hiện tại, không có link. */
export default function Breadcrumb({ items }) {
  return (
    <nav aria-label="Breadcrumb" className={styles.breadcrumb}>
      {items.map((item, index) => (
        <Fragment key={item.label}>
          {index > 0 && <span aria-hidden="true">/</span>}
          {item.to && index < items.length - 1
            ? <Link to={item.to} className={styles.link}>{item.label}</Link>
            : <span aria-current={index === items.length - 1 ? 'page' : undefined}>{item.label}</span>}
        </Fragment>
      ))}
    </nav>
  );
}
