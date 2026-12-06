import Price from "../../../flashsale/components/Price";
import { displayPrice } from "../../../flashsale/pricing";
import { useMemo } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import Badge from "../../../../components/ui/Badge/Badge";
import { Alert, Breadcrumb, Card, ProductImage } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { useToast } from "../../../../components/ui/Toast/ToastContext";
import { formatDateTime, formatVnd, specSummary } from "../../../../utils/format";
import { useWorkingBuild } from "../../hooks/useWorkingBuild";
import { incompatibilityReason } from "../../compatibility";
import styles from "./BuildReviewPage.module.css";

/** BLD-03 Build Review (Default / Added to cart toast / Reopened saved build – discontinued part). */
export default function BuildReviewPage() {
  const { buildId } = useParams();
  const build = useWorkingBuild(buildId);
  const navigate = useNavigate();
  const toast = useToast();

  const issue = build.slots.find((s) => s.state === "error" || s.state === "warning");
  const suggestions = useMemo(() => {
    if (!issue) return [];
    const others = { ...build.selected };
    delete others[issue.category];
    return build.products
      .filter((p) => p.category === issue.category && p.id !== issue.product?.id && p.availableQuantity > 0 && p.active && !incompatibilityReason(p, others))
      .slice(0, 3);
  }, [issue, build.selected, build.products]);

  if (build.isLoading) return <PageLoader />;
  if (!build.serverBuild)
    return (
      <div className={styles.page}>
        <Alert tone="error" title="Không tìm thấy build">
          Build có thể đã bị xoá. <Link to="/account/builds">Xem build đã lưu</Link>
        </Alert>
      </div>
    );

  const { slots, errors, warnings, missingRequired, total, targetBudget, wattage, psuWattage } = build;
  const unavailable = slots.filter((s) => s.product && (s.product.availableQuantity <= 0 || s.product.active === false));
  const serverChecks = build.serverBuild.compatibility || [];
  const complete = !missingRequired.length;

  const addAll = async () => {
    await build.addToCart();
    toast.success("Đã thêm cả build vào giỏ", { description: `${slots.filter((s) => s.product).length} linh kiện · ${formatVnd(total)}`, action: { label: "Xem giỏ", to: "/cart" } });
  };

  const share = async () => {
    try {
      await navigator.clipboard.writeText(window.location.href);
      toast.success("Đã sao chép liên kết build");
    } catch {
      toast.info(window.location.href);
    }
  };

  return (
    <div className={styles.page}>
      <Breadcrumb items={[{ label: "Tài khoản", to: "/account" }, { label: "Build đã lưu", to: "/account/builds" }, { label: build.name }]} />
      <div className={styles.head}>
        <div>
          <h1 className="h1">{build.name}</h1>
          <div className={styles.badges}>
            {errors.length ? <Badge status="error">{errors.length} lỗi chặn</Badge> : <Badge status="success">Tương thích</Badge>}
            {complete ? <Badge status="success">Đủ {slots.filter((s) => s.product).length}/8 linh kiện</Badge> : <Badge status="neutral">Thiếu {missingRequired.length} linh kiện</Badge>}
            {warnings.length > 0 && <Badge status="warning">{warnings.length} cảnh báo</Badge>}
            {build.updatedAt && (
              <Badge status="neutral" icon={false}>
                Cập nhật {formatDateTime(build.updatedAt)}
              </Badge>
            )}
          </div>
        </div>
        <div className={styles.headActions}>
          <Button variant="ghost" icon="share" onClick={share}>
            Chia sẻ
          </Button>
          <Button variant="secondary" onClick={() => navigate(`/builder?buildId=${build.buildId}`)}>
            Tùy chỉnh
          </Button>
        </div>
      </div>

      {unavailable.length > 0 && (
        <Alert tone="warning" title="Một số linh kiện không còn bán">
          {unavailable.map((s) => s.product.name).join(", ")} đã hết hàng hoặc ngừng kinh doanh. Chọn sản phẩm thay thế bên dưới trước khi đặt hàng.
        </Alert>
      )}

      <div className={styles.layout}>
        <div className={styles.main}>
          <Card>
            <h2 className="h3">Kết quả kiểm tra tương thích</h2>
            <ul className={styles.checks}>
              {serverChecks.map((c) => (
                <li key={c.rule} className={c.status === "PASS" ? styles.pass : styles.warn}>
                  <Icon name={c.status === "PASS" ? "check" : "alert"} size={16} />
                  {c.message}
                </li>
              ))}
              {slots
                .filter((s) => s.message)
                .map((s) => (
                  <li key={s.category} className={styles.warn}>
                    <Icon name="alert" size={16} />
                    {s.meta.short}: {s.message}
                  </li>
                ))}
              {!serverChecks.length && !slots.some((s) => s.message) && (
                <li className={styles.pass}>
                  <Icon name="check" size={16} /> Chưa phát hiện xung đột.
                </li>
              )}
            </ul>
            <p className="caption text-tertiary">Một số ràng buộc vật lý (khe hở RAM–tản) không được kiểm tra tự động.</p>
          </Card>

          <div className={styles.table}>
            <div className={`${styles.tr} ${styles.th}`}>
              <span>Loại</span>
              <span>Linh kiện</span>
              <span>Tồn kho</span>
              <span className={styles.right}>Giá</span>
            </div>
            {slots.map((s) => (
              <div key={s.category} className={`${styles.tr} ${s.state === "warning" ? styles.rowWarn : s.state === "error" ? styles.rowError : ""}`}>
                <span className="text-secondary">{s.meta.short}</span>
                {s.product ? (
                  <span className={styles.part}>
                    <ProductImage src={s.product.imageUrl} size={32} iconSize={18} />
                    <span>
                      <strong>{s.product.name}</strong>
                      <span className="caption text-tertiary">{specSummary(s.product)}</span>
                    </span>
                  </span>
                ) : (
                  <span className="text-tertiary">— Chưa chọn —</span>
                )}
                <span>
                  {s.product &&
                    (s.product.active === false ? (
                      <Badge status="error">Ngừng bán</Badge>
                    ) : s.product.availableQuantity <= 0 ? (
                      <Badge status="error">Hết hàng</Badge>
                    ) : (
                      <Badge status="success">Còn {s.product.availableQuantity}</Badge>
                    ))}
                </span>
                <span className={styles.right}>{s.product ? <>{s.product.quantity > 1 && <span>{s.product.quantity} ? </span>}<Price product={s.product} /></> : ""}</span>
              </div>
            ))}
          </div>

          {issue && suggestions.length > 0 && (
            <section>
              <h2 className="h3">
                Gợi ý thay thế cho {issue.meta.short} ({issue.state === "error" ? "giải quyết lỗi" : "giải quyết cảnh báo"})
              </h2>
              <div className={styles.suggestions}>
                {suggestions.map((p) => {
                  const diff = displayPrice(p).price - (displayPrice(issue.product).price || 0);
                  return (
                    <Card key={p.id} padding="md" className={styles.suggestion}>
                      <div className={styles.part}>
                        <ProductImage src={p.imageUrl} size={40} iconSize={20} />
                        <span>
                          <strong>{p.name}</strong>
                          <span className="caption text-tertiary">{specSummary(p)}</span>
                        </span>
                      </div>
                      <p className="body-sm">
                        <Price product={p} />{" "}
                        <span className="text-tertiary">
                          ({diff >= 0 ? "+" : "−"} {formatVnd(Math.abs(diff))})
                        </span>
                      </p>
                      <Button variant="secondary" block onClick={() => build.select(p).then(() => toast.success("Đã thay thế – build được kiểm tra lại"))}>
                        Thay bằng sản phẩm này
                      </Button>
                    </Card>
                  );
                })}
              </div>
              <p className="caption text-tertiary">Sau khi thay → hệ thống kiểm tra lại toàn bộ build.</p>
            </section>
          )}
        </div>

        <aside className={styles.side}>
          <h2 className="h3">Tổng quan</h2>
          <dl className={styles.dl}>
            <dt>Tổng giá</dt>
            <dd>{formatVnd(total)}</dd>
            <dt>Ngân sách</dt>
            <dd>{targetBudget ? formatVnd(targetBudget) : "—"}</dd>
            {targetBudget ? (
              <>
                <dt>Chênh lệch</dt>
                <dd className={total > targetBudget ? styles.over : ""}>
                  {total > targetBudget ? "+" : "−"} {formatVnd(Math.abs(total - targetBudget))}
                </dd>
              </>
            ) : null}
            <dt>Công suất ước tính</dt>
            <dd>
              {wattage}W{psuWattage ? ` / ${psuWattage}W` : ""}
            </dd>
          </dl>
          <div className={styles.total}>
            <span>Tổng cộng</span>
            <strong>{formatVnd(total)}</strong>
          </div>
          <Button block size="lg" onClick={addAll} loading={build.addingToCart} disabled={!build.canCheckout || unavailable.length > 0}>
            Thêm cả build vào giỏ
          </Button>
          <p className="caption text-tertiary">Giá & tồn kho cập nhật theo thời gian thực. Khi giá đổi sẽ hiện thông báo và yêu cầu xác nhận lại.</p>
        </aside>
      </div>
    </div>
  );
}
