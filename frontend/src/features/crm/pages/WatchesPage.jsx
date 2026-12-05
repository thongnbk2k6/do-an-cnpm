import { Link } from "react-router-dom";
import Badge from "../../../components/ui/Badge/Badge";
import Button from "../../../components/ui/Button/Button";
import Checkbox from "../../../components/ui/Checkbox/Checkbox";
import { Card, EmptyState } from "../../../components/ui/misc/misc";
import { PageLoader } from "../../../components/ui/Spinner/Spinner";
import { formatDate, formatVnd } from "../../../utils/format";
import { useMarketingPreference, useSetMarketing, useToggleWatch, useWatches } from "../hooks/useWatch";
import styles from "./crm.module.css";

/** Tài khoản → Sản phẩm theo dõi: giá lúc theo dõi so với giá hiện tại, bỏ theo dõi, bật/tắt email gợi ý. */
export default function WatchesPage() {
  const { data: watches = [], isLoading } = useWatches();
  const { data: marketing } = useMarketingPreference();
  const toggle = useToggleWatch();
  const setMarketing = useSetMarketing();

  if (isLoading) return <PageLoader />;

  return (
    <div className={styles.section}>
      <div>
        <h1 className="h2">Sản phẩm theo dõi</h1>
        <p className="body-sm text-secondary">
          Chúng tôi email cho bạn khi sản phẩm giảm giá, có hàng trở lại hoặc có cập nhật. Bỏ theo dõi để ngừng nhận.
        </p>
      </div>

      {watches.length === 0 ? (
        <EmptyState
          icon="bell"
          title="Bạn chưa theo dõi sản phẩm nào"
          description="Bấm “Theo dõi giá & hàng” trên trang sản phẩm để được báo khi giảm giá."
          action={<Button to="/products">Xem sản phẩm</Button>}
        />
      ) : (
        <Card padding="md">
          <ul className={styles.watchList}>
            {watches.map((w) => {
              const diff = w.watchedPrice - w.currentPrice;
              const pct = w.watchedPrice > 0 ? Math.round((diff * 100) / w.watchedPrice) : 0;
              return (
                <li key={w.productId} className={styles.watchRow}>
                  {w.imageUrl ? <img src={w.imageUrl} alt="" className={styles.thumb} /> : <span className={styles.thumb} />}
                  <div className={styles.interestBody}>
                    <Link to={`/products/${w.productId}`}>{w.name}</Link>
                    <span className="caption text-tertiary">
                      {w.brand} · theo dõi từ {formatDate(w.watchedAt)}
                    </span>
                  </div>
                  <div className={styles.watchPrice}>
                    <strong>{formatVnd(w.currentPrice)}</strong>
                    {diff > 0 ? (
                      <Badge status="success">Giảm {pct}% so với lúc theo dõi</Badge>
                    ) : diff < 0 ? (
                      <span className="caption text-tertiary">Lúc theo dõi: {formatVnd(w.watchedPrice)}</span>
                    ) : (
                      <span className="caption text-tertiary">Giá chưa đổi</span>
                    )}
                    {!w.inStock && <Badge status="warning">Tạm hết hàng</Badge>}
                  </div>
                  <Button
                    variant="secondary"
                    size="sm"
                    loading={toggle.isPending && toggle.variables?.productId === w.productId}
                    onClick={() => toggle.mutate({ productId: w.productId, watch: false })}
                  >
                    Bỏ theo dõi
                  </Button>
                </li>
              );
            })}
          </ul>
        </Card>
      )}

      <Card padding="md">
        <h2 className="h3">Email gợi ý & ưu đãi</h2>
        <p className="body-sm text-secondary" style={{ margin: "4px 0 12px" }}>
          Ngoài thông báo về sản phẩm bạn theo dõi, bạn có muốn nhận gợi ý sản phẩm và ưu đãi phù hợp với sở thích không?
          Tần suất tối đa 2 email mỗi tuần.
        </p>
        <Checkbox
          checked={!!marketing?.marketingOptIn}
          disabled={setMarketing.isPending}
          onChange={(e) => setMarketing.mutate(e.target.checked)}
          label={
            marketing?.marketingOptIn
              ? `Đang nhận email gợi ý & ưu đãi (đồng ý từ ${formatDate(marketing.optInAt)})`
              : "Nhận email gợi ý & ưu đãi"
          }
        />
      </Card>
    </div>
  );
}
