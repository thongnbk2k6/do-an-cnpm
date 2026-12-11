import { useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import Badge from "../../../../components/ui/Badge/Badge";
import { Breadcrumb, Chip, EmptyState } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { CATEGORY_META, USE_CASE_LABEL } from "../../../../utils/constants";
import { formatVnd } from "../../../../utils/format";
import { useAddComboToCart, useCombos } from "../../hooks/useCombos";
import styles from "./PrebuiltPage.module.css";

const USE_CASE_ICON = { OFFICE: "office", DEV: "code", GAMING: "game", STREAMING: "video", WORKSTATION: "pen", AI: "brain" };

function ComboCard({ combo, cart }) {
  const [open, setOpen] = useState(false);
  const shown = open ? combo.items : combo.items.slice(0, 4);
  const pending = cart.isPending && cart.pendingId === combo.comboId;
  // FR-13/FR-19: cảnh báo tương thích chỉ để khách biết, không chặn thêm vào giỏ.
  const notices = (combo.compatibility || []).filter((r) => r.status === "WARNING" || r.status === "UNKNOWN");
  return (
    <article className={styles.card}>
      <div className={styles.cardHead}>
        <span className={styles.useCaseIcon}>
          <Icon name={USE_CASE_ICON[combo.useCase] || "office"} size={28} />
        </span>
        <div className={styles.headText}>
          <span className={styles.useCase}>{USE_CASE_LABEL[combo.useCase] || combo.useCase}</span>
          <h3 className={styles.name}>{combo.name}</h3>
        </div>
      </div>
      {combo.description && <p className="body-sm text-secondary">{combo.description}</p>}

      <ul className={styles.items}>
        {shown.map((item) => (
          <li key={item.productId}>
            <span className={styles.itemCat}>{CATEGORY_META[item.category]?.short || item.category}</span>
            <Link to={`/products/${item.productId}`} className={styles.itemName} title={item.name}>
              {item.quantity > 1 ? `${item.quantity} × ` : ""}
              {item.name}
            </Link>
            <span><strong>{formatVnd(item.price)}</strong>{item.flashSale && !item.flashSale.reason &&
              <del className="caption text-tertiary"> {formatVnd(item.originalPrice)}</del>}</span>
          </li>
        ))}
      </ul>
      {combo.items.length > 4 && (
        <button className={styles.more} onClick={() => setOpen((o) => !o)}>
          {open ? "Thu gọn" : `Xem đủ ${combo.items.length} linh kiện`}
          <Icon name="chevronDown" size={14} style={{ transform: open ? "rotate(180deg)" : "none" }} />
        </button>
      )}

      {notices.length > 0 && (
        <ul className={styles.notices} aria-label="Lưu ý tương thích">
          {notices.map((r) => (
            <li key={r.rule}>
              <Icon name="alert" size={14} /> {r.message}
            </li>
          ))}
        </ul>
      )}

      <div className={styles.footer}>
        <div>
          <p className={styles.price}>{formatVnd(combo.total)}</p>
          {combo.available ? <Badge status="success">Sẵn hàng</Badge> : <Badge status="error">Tạm hết linh kiện</Badge>}
        </div>
        <Button icon="cart" onClick={() => cart.add(combo.comboId)} disabled={!combo.available} loading={pending}>
          Thêm vào giỏ
        </Button>
      </div>
    </article>
  );
}

/** PC lắp sẵn: danh sách combo dựng sẵn theo nhu cầu (GET /api/v1/combos?useCase=). */
export default function PrebuiltPage() {
  const [params, setParams] = useSearchParams();
  const useCase = params.get("useCase") || "";
  const { data: combos = [], isLoading, isError } = useCombos(useCase);
  const cart = useAddComboToCart();

  const select = (value) => {
    const next = new URLSearchParams(params);
    if (value) next.set("useCase", value);
    else next.delete("useCase");
    setParams(next);
  };

  return (
    <div className={styles.page}>
      <Breadcrumb items={[{ label: "Trang chủ", to: "/" }, { label: "PC lắp sẵn" }]} />
      <div className={styles.titleRow}>
        <h1 className="h1">PC lắp sẵn</h1>
        <span className="body-sm text-secondary">{combos.length} cấu hình</span>
      </div>
      <p className="body-sm text-secondary">
        Cấu hình đã được kiểm tra tương thích. Bấm “Thêm vào giỏ” để thêm toàn bộ linh kiện của cấu hình vào giỏ hàng.
      </p>

      <div className={styles.filters}>
        <Chip active={!useCase} onClick={() => select("")}>
          Tất cả
        </Chip>
        {Object.entries(USE_CASE_LABEL).map(([value, label]) => (
          <Chip key={value} active={useCase === value} onClick={() => select(value)}>
            {label}
          </Chip>
        ))}
      </div>

      {isLoading ? (
        <PageLoader />
      ) : isError || combos.length === 0 ? (
        <EmptyState
          icon="office"
          title={isError ? "Không tải được danh sách cấu hình" : "Chưa có cấu hình cho nhu cầu này"}
          description="Bạn có thể tự build hoặc để AI gợi ý cấu hình theo ngân sách."
          action={
            <>
              <Button variant="secondary" to="/builder">
                Build PC thủ công
              </Button>
              <Button to="/builder/ai" icon="sparkle">
                Build with AI
              </Button>
            </>
          }
        />
      ) : (
        <div className={styles.grid}>
          {combos.map((combo) => (
            <ComboCard key={combo.comboId} combo={combo} cart={cart} />
          ))}
        </div>
      )}
    </div>
  );
}
