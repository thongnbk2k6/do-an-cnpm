import Button from "../../components/ui/Button/Button";
import { EmptyState, Card } from "../../components/ui/misc/misc";

/** Trang tạm cho các link chưa có màn hình (chính sách, hướng dẫn, khuyến mãi admin...). */
export default function ComingSoonPage({ admin = false }) {
  return (
    <div style={{ maxWidth: 720, margin: "48px auto", padding: "0 16px", width: "100%" }}>
      <Card>
        <EmptyState
          icon="calendar"
          title="Trang đang được xây dựng"
          description="Nội dung này sẽ có trong các sprint tiếp theo."
          action={<Button to={admin ? "/admin" : "/"}>{admin ? "Về Dashboard" : "Về trang chủ"}</Button>}
        />
      </Card>
    </div>
  );
}
