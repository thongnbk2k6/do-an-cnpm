import { Link } from "react-router-dom";
import Icon from "../../../components/ui/Icon/Icon";
import { ProductImage } from "../../../components/ui/misc/misc";
import styles from "./AuthLayout.module.css";

/** Layout chia đôi của AUTH-01/02/03: panel giới thiệu bên trái + form bên phải. */
export default function AuthLayout({ heading, benefits = [], showImage = true, children }) {
  return (
    <div className={styles.shell}>
      <section className={styles.aside}>
        <div className={styles.asideInner}>
          <Link to="/" className={styles.logo}>
            <span className={styles.mark}>
              <Icon name="cpu" size={18} />
            </span>
            SMART PC
          </Link>
          <h1 className={styles.heading}>{heading}</h1>
          <ul className={styles.benefits}>
            {benefits.map((b) => (
              <li key={b}>
                <Icon name="check" size={16} /> {b}
              </li>
            ))}
          </ul>
          {showImage && <ProductImage height={260} className={styles.image} />}
        </div>
      </section>
      <section className={styles.main}>
        <div className={styles.form}>{children}</div>
      </section>
    </div>
  );
}
