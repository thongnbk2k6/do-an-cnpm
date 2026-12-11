import { Link } from "react-router-dom";
import Icon from "../../../components/ui/Icon/Icon";
import styles from "./AuthLayout.module.css";

export default function AuthLayout({ heading, benefits = [], children }) {
  const logo = (
    <Link to="/" className={styles.logo} aria-label="Smart PC - về trang chủ">
      <span className={styles.mark}><Icon name="cpu" size={20} /></span>
      <span>SMART<span className={styles.logoAccent}>PC</span><small>BUILDER</small></span>
    </Link>
  );
  return (
    <div className={styles.shell}>
      <section className={styles.aside}>
        <div className={styles.asideInner}>
          {logo}
          <div className={styles.intro}>
            <span className={styles.eyebrow}>BUILD YOUR OWN PC</span>
            <h1 className={styles.heading}>{heading}</h1>
            <p className={styles.description}>Bắt đầu hành trình xây dựng bộ PC dành riêng cho bạn.</p>
            <ul className={styles.benefits}>
              {benefits.map((benefit) => <li key={benefit}><span className={styles.check}><Icon name="check" size={14} /></span>{benefit}</li>)}
            </ul>
          </div>
          <div className={styles.showcase} aria-hidden="true">
            <div><span>YOUR BUILD.</span><strong>YOUR RULES.</strong></div>
            <img src="/images/products/case-nzxt-h5.webp" alt="" />
          </div>
          <p className={styles.asideFooter}>SMART PC BUILDER <span>•</span> BUILD THE WAY YOU PLAY</p>
        </div>
      </section>
      <main className={styles.main}>
        <div className={styles.mobileLogo}>{logo}</div>
        <div className={styles.form}>{children}</div>
        <p className={styles.mainFooter}>© Smart PC Builder</p>
      </main>
    </div>
  );
}
