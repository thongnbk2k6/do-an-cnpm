import { useMemo, useRef, useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import Badge from "../../../../components/ui/Badge/Badge";
import Modal from "../../../../components/ui/Modal/Modal";
import { Card, EmptyState, Tabs } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { useToast } from "../../../../components/ui/Toast/ToastContext";
import { formatDateTime, formatVnd } from "../../../../utils/format";
import { BUILD_SLOTS, CATEGORY_META } from "../../../../utils/constants";
import { currentBuildStore, useBuildActions, useBuilds } from "../../hooks/useBuilder";
import styles from "./SavedBuildsPage.module.css";

const REQUIRED = BUILD_SLOTS.filter((c) => CATEGORY_META[c].required);

function buildStatus(b) {
  const cats = new Set(b.items.map((i) => i.category));
  const complete = REQUIRED.every((c) => cats.has(c));
  const incompatible = b.compatibility.filter((c) => c.status === "WARNING").length;
  const unavailable = b.items.filter((i) => !i.active || i.availableQuantity < i.quantity).length;
  return { complete, incompatible, unavailable };
}

function BuildMenu({ onRename, onDelete, onShare, onOpen }) {
  const [open, setOpen] = useState(false);
  const ref = useRef(null);
  useEffect(() => {
    const h = (e) => ref.current && !ref.current.contains(e.target) && setOpen(false);
    document.addEventListener("mousedown", h);
    return () => document.removeEventListener("mousedown", h);
  }, []);
  return (
    <div className={styles.menuWrap} ref={ref}>
      <button className={styles.menuBtn} onClick={() => setOpen((o) => !o)} aria-label="Thao tác">
        <Icon name="more" size={18} />
      </button>
      {open && (
        <div className={styles.menu} onClick={() => setOpen(false)}>
          <button onClick={onOpen}>Xem review</button>
          <button onClick={onRename}>Đổi tên</button>
          <button onClick={onShare}>Chia sẻ link</button>
          <button className={styles.danger} onClick={onDelete}>
            Xóa
          </button>
        </div>
      )}
    </div>
  );
}

/** BLD-04 Build đã lưu. */
export default function SavedBuildsPage() {
  const { data: builds = [], isLoading } = useBuilds();
  const { addToCart, destroy, rename, create } = useBuildActions();
  const navigate = useNavigate();
  const toast = useToast();
  const [tab, setTab] = useState("all");
  const [keyword, setKeyword] = useState("");
  const [sort, setSort] = useState("updated");
  const [toDelete, setToDelete] = useState(null);

  const list = useMemo(() => {
    let l = builds.map((b) => ({ ...b, status: buildStatus(b) }));
    if (tab === "draft") l = l.filter((b) => !b.status.complete);
    if (tab === "complete") l = l.filter((b) => b.status.complete);
    if (keyword) l = l.filter((b) => b.name.toLowerCase().includes(keyword.toLowerCase()));
    if (sort === "price") l = [...l].sort((a, b) => b.total - a.total);
    return l;
  }, [builds, tab, keyword, sort]);

  const counts = { all: builds.length, complete: builds.filter((b) => buildStatus(b).complete).length };
  counts.draft = counts.all - counts.complete;

  if (isLoading) return <PageLoader />;

  const open = (b) => {
    currentBuildStore.set(b.buildId);
    navigate(`/builder?buildId=${b.buildId}`);
  };

  return (
    <>
      <div className={styles.head}>
        <h1 className="h1">Build đã lưu</h1>
        <Button icon="plus" onClick={() => create.mutate({ name: "Build mới" }, { onSuccess: (b) => navigate(`/builder?buildId=${b.buildId}`) })}>
          Build mới
        </Button>
      </div>
      <Tabs
        value={tab}
        onChange={setTab}
        items={[
          { value: "all", label: `Tất cả (${counts.all})` },
          { value: "draft", label: `Nháp (${counts.draft})` },
          { value: "complete", label: `Hoàn chỉnh (${counts.complete})` },
        ]}
      />
      <div className={styles.toolbar}>
        <div className={styles.search}>
          <Icon name="search" size={16} />
          <input value={keyword} onChange={(e) => setKeyword(e.target.value)} placeholder="Tìm build..." />
        </div>
        <select className={styles.sort} value={sort} onChange={(e) => setSort(e.target.value)}>
          <option value="updated">Mới cập nhật</option>
          <option value="price">Giá cao → thấp</option>
        </select>
      </div>

      {list.length === 0 ? (
        <Card>
          <EmptyState icon="cpu" title="Chưa có build nào" description="Tạo build thủ công hoặc để AI gợi ý cấu hình." action={<Button to="/builder">Bắt đầu build</Button>} />
        </Card>
      ) : (
        <div className={styles.grid}>
          {list.map((b) => (
            <Card key={b.buildId} padding="md" className={styles.card}>
              <div className={styles.cardHead}>
                <span className={styles.icon}>
                  <Icon name="cpu" size={20} />
                </span>
                <div className={styles.cardTitle}>
                  <strong>{b.name}</strong>
                  <span className="caption text-tertiary">
                    {b.items.length}/8 linh kiện{b.updatedAt ? ` · Cập nhật ${formatDateTime(b.updatedAt)}` : ""}
                  </span>
                </div>
                <BuildMenu
                  onOpen={() => navigate(`/builder/${b.buildId}/review`)}
                  onRename={() => {
                    const name = window.prompt("Tên build mới", b.name);
                    if (name?.trim()) rename.mutate({ buildId: b.buildId, name: name.trim() });
                  }}
                  onShare={() => {
                    navigator.clipboard?.writeText(`${window.location.origin}/builder/${b.buildId}/review`);
                    toast.success("Đã sao chép liên kết");
                  }}
                  onDelete={() => setToDelete(b)}
                />
              </div>
              <div className={styles.badges}>
                {b.status.complete ? <Badge status="success">Hoàn chỉnh</Badge> : <Badge status="neutral" icon={false}>Nháp</Badge>}
                {b.status.incompatible ? <Badge status="error">{b.status.incompatible} lỗi</Badge> : b.items.length > 1 && <Badge status="success">Tương thích</Badge>}
                {b.status.unavailable > 0 && <Badge status="warning">{b.status.unavailable} linh kiện hết hàng</Badge>}
              </div>
              <div className={styles.cardFoot}>
                <strong className={styles.total}>{formatVnd(b.total)}</strong>
                {b.items.some(i => i.flashSale && !i.flashSale.reason) &&
                  <del className="caption text-tertiary">{formatVnd(b.items.reduce((sum, i) => sum + (i.originalPrice ?? i.price) * i.quantity, 0))}</del>}
                <Button
                  variant="ghost"
                  disabled={!b.items.length}
                  onClick={() => addToCart.mutate(b.buildId, { onSuccess: () => toast.success("Đã thêm build vào giỏ", { action: { label: "Xem giỏ", to: "/cart" } }) })}
                >
                  Thêm vào giỏ
                </Button>
                <Button variant="secondary" onClick={() => open(b)}>
                  Mở
                </Button>
              </div>
            </Card>
          ))}
        </div>
      )}
      <p className="caption text-tertiary">Menu ⋯ : Xem review · Đổi tên · Chia sẻ link · Xóa (có xác nhận).</p>

      <Modal
        open={!!toDelete}
        onClose={() => setToDelete(null)}
        title="Xóa build?"
        icon="trash"
        tone="error"
        footer={
          <>
            <Button variant="secondary" onClick={() => setToDelete(null)}>
              Hủy
            </Button>
            <Button
              variant="danger"
              loading={destroy.isPending}
              onClick={() => destroy.mutate(toDelete.buildId, { onSuccess: () => {
                    setToDelete(null);
                    toast.success("Đã xóa build");
                  } })}
            >
              Xóa
            </Button>
          </>
        }
      >
        “{toDelete?.name}” sẽ bị xóa vĩnh viễn và không thể khôi phục.
      </Modal>
    </>
  );
}
