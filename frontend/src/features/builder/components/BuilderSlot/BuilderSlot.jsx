import Price from "../../../flashsale/components/Price";
import { Link } from "react-router-dom";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import { ProductImage } from "../../../../components/ui/misc/misc";
import { specSummary } from "../../../../utils/format";
import styles from "./BuilderSlot.module.css";

const STATE_ICON = { selected: "check", empty: "circle", error: "x", warning: "alert" };

/**
 * Một dòng linh kiện trong PC Builder (Figma: Builder Slot 19:97).
 * slot = { category, meta, product?, state: selected|empty|error|warning, message? }
 */
export default function BuilderSlot({ slot, onChoose, onRemove, readOnly = false }) {
  const { meta, product, state, message } = slot;
  return (
    <div className={`${styles.slot} ${styles[state]}`} id={`slot-${slot.category}`}>
      <div className={styles.row}>
        <div className={styles.category}>
          <Icon name={STATE_ICON[state]} size={18} className={styles.stateIcon} />
          <div>
            <p className={styles.catName}>{meta.short}</p>
            <p className={styles.required}>{meta.required ? "Bắt buộc" : "Tùy chọn"}</p>
          </div>
        </div>

        {product ? (
          <>
            <ProductImage src={product.imageUrl} size={56} />
            <div className={styles.info}>
              <Link to={`/products/${product.id}`} className={styles.name}>
                {product.name}
              </Link>
              <p className={styles.specs}>{specSummary(product)}</p>
            </div>
            <p className={styles.price}>{product.quantity > 1 && <span>{product.quantity} ? </span>}<Price product={product} /></p>
            {!readOnly && (
              <>
                <Button variant="secondary" onClick={onChoose}>
                  Đổi
                </Button>
                <button className={styles.remove} onClick={onRemove} aria-label={`Bỏ ${meta.short}`}>
                  <Icon name="x" size={18} />
                </button>
              </>
            )}
          </>
        ) : readOnly ? (
          <p className={styles.emptyText}>Chưa chọn</p>
        ) : (
          <button className={styles.empty} onClick={onChoose}>
            <Icon name="plus" size={18} /> Chọn {meta.short}
          </button>
        )}
      </div>

      {(state === "error" || state === "warning") && message && (
        <div className={styles.message}>
          <Icon name={state === "error" ? "x" : "alert"} size={16} className={styles.stateIcon} />
          <p>
            {state === "error" ? "Lỗi chặn: " : "Cảnh báo: "}
            {message}
          </p>
          {!readOnly && (
            <button className={styles.fix} onClick={onChoose}>
              Xem {meta.short} phù hợp →
            </button>
          )}
        </div>
      )}
    </div>
  );
}
