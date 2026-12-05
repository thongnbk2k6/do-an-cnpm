import { useState } from "react";
import Button from "../../../components/ui/Button/Button";
import Checkbox from "../../../components/ui/Checkbox/Checkbox";
import Modal from "../../../components/ui/Modal/Modal";

/**
 * Popup sau 45 giây xem thực (tối đa 1 lần mỗi phiên).
 * - mode "login": khách chưa đăng nhập → mời đăng nhập (quay lại đúng trang nhờ ?redirect=).
 * - mode "watch": khách đã đăng nhập, chưa theo dõi → mời theo dõi + ô đồng ý nhận email marketing
 *   (mặc định KHÔNG tick; ẩn nếu khách đã đồng ý trước đó).
 */
export default function EngagePopup({ open, mode, onClose, productName, redirectTo, showOptIn, onWatch, watching }) {
  const [optIn, setOptIn] = useState(false);

  if (mode === "watch") {
    return (
      <Modal
        open={open}
        onClose={onClose}
        icon="bell"
        title="Theo dõi sản phẩm này?"
        footer={
          <>
            <Button variant="secondary" onClick={onClose}>
              Để sau
            </Button>
            <Button icon="bell" loading={watching} onClick={() => onWatch(optIn)}>
              Theo dõi
            </Button>
          </>
        }
      >
        <p>
          Chúng tôi sẽ email cho bạn khi <strong>{productName}</strong> giảm giá, có hàng trở lại hoặc có cập nhật mới.
          Bạn có thể bỏ theo dõi bất cứ lúc nào.
        </p>
        {showOptIn && (
          <div style={{ marginTop: 12 }}>
            <Checkbox
              checked={optIn}
              onChange={(e) => setOptIn(e.target.checked)}
              label="Nhận thêm gợi ý sản phẩm & ưu đãi phù hợp với tôi qua email"
            />
          </div>
        )}
      </Modal>
    );
  }

  return (
    <Modal
      open={open}
      onClose={onClose}
      icon="bell"
      title="Nhận thông tin & ưu đãi cho sản phẩm này"
      footer={
        <>
          <Button variant="secondary" onClick={onClose}>
            Để sau
          </Button>
          <Button to={`/login?redirect=${encodeURIComponent(redirectTo)}`} onClick={onClose}>
            Đăng nhập
          </Button>
        </>
      }
    >
      <p>
        Bạn đang quan tâm <strong>{productName}</strong>? Đăng nhập để được báo ngay khi sản phẩm giảm giá, có hàng trở
        lại và nhận ưu đãi dành riêng cho bạn.
      </p>
    </Modal>
  );
}
