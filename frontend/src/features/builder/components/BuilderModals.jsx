import { displayPrice } from "../../flashsale/pricing";
import { useState } from "react";
import { Link } from "react-router-dom";
import Icon from "../../../components/ui/Icon/Icon";
import Button from "../../../components/ui/Button/Button";
import Checkbox from "../../../components/ui/Checkbox/Checkbox";
import Modal from "../../../components/ui/Modal/Modal";
import { ProductImage } from "../../../components/ui/misc/misc";
import { formatVnd } from "../../../utils/format";
import { incompatibilityReason } from "../compatibility";
import styles from "./BuilderModals.module.css";

/**
 * BLD-01 Replace confirm — xác nhận khi thay linh kiện làm ảnh hưởng các linh kiện khác.
 * onConfirm(keepOthers: boolean)
 */
export function ReplaceModal({ open, current, next, selected, meta, onCancel, onConfirm }) {
  if (!open || !current || !next) return null;
  const after = { ...selected, [next.category]: next };
  const impacts = Object.entries(after)
    .filter(([cat]) => cat !== next.category)
    .map(([, p]) => ({ p, reason: incompatibilityReason(p, after) }))
    .filter((x) => x.reason);
  const diff = displayPrice(next).price - displayPrice(current).price;
  return (
    <Modal
      open={open}
      onClose={onCancel}
      title={`Thay ${meta?.short}?`}
      width={560}
      footer={
        <>
          <Button variant="ghost" onClick={onCancel}>
            Hủy
          </Button>
          <Button variant="secondary" onClick={() => onConfirm(true)}>
            Thay & giữ nguyên
          </Button>
          {impacts.length > 0 && <Button onClick={() => onConfirm(false)}>Thay & gỡ linh kiện xung đột</Button>}
        </>
      }
    >
      <div className={styles.compare}>
        <div className={styles.part}>
          <ProductImage src={current.imageUrl} productId={current.id} alt={current.name} size={40} iconSize={20} />
          <div>
            <p className="caption text-tertiary">Hiện tại</p>
            <strong>{current.name}</strong>
            <p className="caption">{formatVnd(displayPrice(current).price)}</p>
          </div>
        </div>
        <Icon name="chevronRight" size={20} />
        <div className={styles.part}>
          <ProductImage src={next.imageUrl} productId={next.id} alt={next.name} size={40} iconSize={20} />
          <div>
            <p className="caption text-tertiary">Thay bằng</p>
            <strong>{next.name}</strong>
            <p className="caption">{formatVnd(displayPrice(next).price)}</p>
          </div>
        </div>
      </div>
      <div className={styles.impact}>
        <strong>Ảnh hưởng tới build</strong>
        <ul>
          {impacts.map(({ p, reason }) => (
            <li key={p.id}>
              {p.name}: {reason}
            </li>
          ))}
          {!impacts.length && <li>Các linh kiện còn lại vẫn tương thích.</li>}
          <li>
            Tổng tiền {diff >= 0 ? "tăng" : "giảm"} {formatVnd(Math.abs(diff))}
          </li>
        </ul>
      </div>
    </Modal>
  );
}

const GUIDE_KEY = "smartpc-builder-guide-seen";
export const guideSeen = () => {
  try {
    return localStorage.getItem(GUIDE_KEY) === "1";
  } catch {
    return true;
  }
};

/** BLD-01 First-visit Guide (overlay). */
export function GuideModal({ open, onClose }) {
  const [dontShow, setDontShow] = useState(true);
  const close = () => {
    try {
      if (dontShow) localStorage.setItem(GUIDE_KEY, "1");
    } catch {
      /* ignore */
    }
    onClose();
  };
  return (
    <Modal
      open={open}
      onClose={close}
      title="Lần đầu build PC?"
      width={560}
      footer={
        <div className={styles.guideFooter}>
          <Checkbox label="Không hiện lại" checked={dontShow} onChange={() => setDontShow((v) => !v)} />
          <Button variant="ghost" onClick={close}>
            Bỏ qua
          </Button>
          <Button onClick={close}>Bắt đầu build</Button>
        </div>
      }
    >
      <p className="body-sm">Hướng dẫn 1 phút giúp bạn hiểu cách chọn linh kiện. Bạn có thể mở lại bất cứ lúc nào từ nút “Hướng dẫn”.</p>
      <ProductImage height={160} className={styles.guideImage} />
      <ol className={styles.steps}>
        <li>Chọn CPU trước – nó quyết định socket và loại RAM</li>
        <li>Hệ thống kiểm tra tương thích sau mỗi lựa chọn</li>
        <li>Lỗi đỏ phải sửa, cảnh báo vàng có thể bỏ qua</li>
      </ol>
      <Link to="/builder/ai" className={styles.aiHint} onClick={close}>
        <Icon name="sparkle" size={16} /> Không rành linh kiện? Thử Build with AI →
      </Link>
    </Modal>
  );
}

/** Hộp nhập ngân sách nhanh. */
export function BudgetModal({ open, value, onClose, onSave }) {
  const [v, setV] = useState(value ? String(value) : "");
  return (
    <Modal
      open={open}
      onClose={onClose}
      title="Ngân sách build"
      footer={
        <>
          <Button variant="ghost" onClick={onClose}>
            Hủy
          </Button>
          <Button
            onClick={() => {
              onSave(v ? Number(v) : null);
              onClose();
            }}
          >
            Lưu
          </Button>
        </>
      }
    >
      <input className={styles.budgetInput} inputMode="numeric" value={v} onChange={(e) => setV(e.target.value.replace(/\D/g, ""))} placeholder="VD: 25000000" autoFocus />
      <p className="caption text-tertiary">{v ? formatVnd(Number(v)) : "Để trống nếu không giới hạn"}</p>
    </Modal>
  );
}
