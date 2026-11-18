import Button from "../../components/ui/Button/Button";
import { EmptyState, Card } from "../../components/ui/misc/misc";

export default function ForbiddenPage() {
  return (
    <div style={{ maxWidth: 720, margin: "48px auto", padding: "0 16px", width: "100%" }}>
      <Card>
        <EmptyState icon="lock" title="Bạn không có quyền truy cập" description="Trang này chỉ dành cho tài khoản có vai trò phù hợp." action={<Button to="/">Về trang chủ</Button>} />
      </Card>
    </div>
  );
}
