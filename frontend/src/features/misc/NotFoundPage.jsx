import Button from "../../components/ui/Button/Button";
import { EmptyState } from "../../components/ui/misc/misc";

export default function NotFoundPage() {
  return (
    <div style={{ minHeight: "100vh", display: "flex", alignItems: "center", justifyContent: "center", background: "var(--color-bg-page)" }}>
      <EmptyState icon="search" title="404 – Không tìm thấy trang" description="Đường dẫn không tồn tại hoặc đã bị thay đổi." action={<Button to="/">Về trang chủ</Button>} />
    </div>
  );
}
