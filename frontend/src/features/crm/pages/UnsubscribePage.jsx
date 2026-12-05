import { useEffect, useRef, useState } from "react";
import { useSearchParams } from "react-router-dom";
import Button from "../../../components/ui/Button/Button";
import { EmptyState } from "../../../components/ui/misc/misc";
import { PageLoader } from "../../../components/ui/Spinner/Spinner";
import { unsubscribeApi } from "../../../api/crmApi";
import { useAuth } from "../../auth/AuthContext";

/**
 * Hủy đăng ký email gợi ý từ link trong email (/unsubscribe?token=...). Không cần đăng nhập.
 * Gọi POST ngay khi trang mở: trình quét link của hộp thư không chạy JavaScript nên không vô tình hủy giúp khách.
 */
export default function UnsubscribePage() {
  const [params] = useSearchParams();
  const token = params.get("token");
  const { user } = useAuth();
  const [state, setState] = useState(token ? "loading" : "invalid");
  const called = useRef(false); // StrictMode chạy effect 2 lần ở dev

  useEffect(() => {
    if (!token || called.current) return;
    called.current = true;
    unsubscribeApi
      .unsubscribe(token)
      .then(() => setState("done"))
      .catch(() => setState("invalid"));
  }, [token]);

  if (state === "loading") return <PageLoader />;
  if (state === "invalid")
    return (
      <EmptyState
        icon="alert"
        title="Link hủy đăng ký không hợp lệ"
        description="Link có thể bị cắt mất một phần. Bạn có thể đăng nhập và tắt nhận email trong mục Tài khoản → Sản phẩm theo dõi."
        action={<Button to="/account/watches">Mở cài đặt email</Button>}
      />
    );
  return (
    <EmptyState
      icon="check"
      title="Bạn đã hủy nhận email gợi ý"
      description="Smart PC Builder sẽ không gửi email gợi ý và ưu đãi cho bạn nữa. Thông báo của sản phẩm bạn đang theo dõi vẫn được gửi; bạn có thể bỏ theo dõi bất cứ lúc nào."
      action={
        <div style={{ display: "flex", gap: 8, justifyContent: "center" }}>
          <Button variant="secondary" to={user ? "/account/watches" : "/login?redirect=/account/watches"}>
            Đổi ý? Bật lại
          </Button>
          <Button to="/">Về trang chủ</Button>
        </div>
      }
    />
  );
}
