import { useNavigate } from "react-router-dom";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import { ProductImage } from "../../../../components/ui/misc/misc";
import { compareStore, useCompare, MAX_COMPARE } from "../../compareStore";
import styles from "./CompareBar.module.css";

/** Thanh so sánh dính đáy màn hình (CUS-02). Ẩn khi chưa chọn sản phẩm nào. */
export default function CompareBar() {
  const items = useCompare();
  const navigate = useNavigate();
  if (!items.length) return null;
  const slots = Array.from({ length: MAX_COMPARE }, (_, i) => items[i]);
  return (
    <div className={styles.bar}>
      <div className={styles.inner}>
        <strong className={styles.title}>
          So sánh ({items.length}/{MAX_COMPARE})
        </strong>
        <div className={styles.slots}>
          {slots.map((it, i) =>
            it ? (
              <div key={it.id} className={styles.slot}>
                <ProductImage src={it.imageUrl} size={28} iconSize={16} />
                <span className={styles.name}>{it.name}</span>
                <button onClick={() => compareStore.remove(it.id)} aria-label={`Bỏ ${it.name}`}>
                  <Icon name="x" size={14} />
                </button>
              </div>
            ) : (
              <div key={`empty-${i}`} className={`${styles.slot} ${styles.empty}`}>
                <Icon name="plus" size={14} /> Thêm sản phẩm
              </div>
            )
          )}
        </div>
        <Button variant="ghost" onClick={compareStore.clear}>
          Xóa
        </Button>
        <Button onClick={() => navigate(`/compare?ids=${items.map((i) => i.id).join(",")}`)} disabled={items.length < 2}>
          So sánh ngay
        </Button>
      </div>
    </div>
  );
}
