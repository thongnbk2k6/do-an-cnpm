import { Link } from "react-router-dom";
import Button from "../../components/ui/Button/Button";
import { Card } from "../../components/ui/misc/misc";
import { INFO_PAGES } from "./infoContent";

const RELATED = [
  ["guides", "Hướng dẫn build PC"],
  ["shipping-policy", "Giao hàng"],
  ["payment", "Thanh toán"],
  ["returns", "Hủy đơn & đổi trả"],
  ["warranty", "Bảo hành"],
  ["privacy", "Quyền riêng tư"],
  ["contact", "Liên hệ & hỗ trợ"],
];

/** Trang hướng dẫn / hỗ trợ / chính sách; nội dung trong infoContent.js. */
export default function InfoPage({ slug }) {
  const page = INFO_PAGES[slug];
  return (
    <div style={{ maxWidth: 1080, margin: "32px auto", padding: "0 16px", width: "100%", display: "grid", gridTemplateColumns: "220px 1fr", gap: 24, alignItems: "start" }}>
      <nav style={{ display: "grid", gap: 8 }} aria-label="Hỗ trợ & chính sách">
        {RELATED.map(([key, label]) => (
          <Link key={key} to={`/${key}`} style={{ fontWeight: key === slug ? 700 : 400 }}>
            {label}
          </Link>
        ))}
      </nav>
      <Card>
        <h1 className="h2">{page.title}</h1>
        {page.intro && <p className="body text-secondary" style={{ marginTop: 8 }}>{page.intro}</p>}
        {page.sections.map((s) => (
          <section key={s.heading} style={{ marginTop: 20 }}>
            <h2 className="h3">{s.heading}</h2>
            <ul style={{ marginTop: 8, paddingLeft: 20, display: "grid", gap: 6 }}>
              {s.items.map((item) => (
                <li key={item}>{item}</li>
              ))}
            </ul>
          </section>
        ))}
        {page.actions && (
          <div style={{ display: "flex", gap: 8, marginTop: 24, flexWrap: "wrap" }}>
            {page.actions.map(([label, to], i) => (
              <Button key={to} to={to} variant={i === 0 ? "primary" : "secondary"}>
                {label}
              </Button>
            ))}
          </div>
        )}
      </Card>
    </div>
  );
}
