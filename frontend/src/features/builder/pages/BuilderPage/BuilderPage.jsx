import { useEffect, useState } from "react";
import { Link, NavLink, useLocation, useNavigate, useSearchParams } from "react-router-dom";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import { Alert } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { useToast } from "../../../../components/ui/Toast/ToastContext";
import { formatDateTime } from "../../../../utils/format";
import { useWorkingBuild } from "../../hooks/useWorkingBuild";
import { incompatibilityReason } from "../../compatibility";
import BuilderSlot from "../../components/BuilderSlot/BuilderSlot";
import ComponentSelector from "../../components/ComponentSelector/ComponentSelector";
import BuildSummary from "../../components/BuildSummary/BuildSummary";
import { BudgetModal, GuideModal, ReplaceModal, guideSeen } from "../../components/BuilderModals";
import styles from "./BuilderPage.module.css";

const STEP_ICON = { selected: "check", empty: "circle", error: "x", warning: "alert" };

/** BLD-01 Manual Builder (Default / Empty / Valid & complete / Selector drawer / Replace modal / Guide overlay). */
export default function BuilderPage() {
  const [params] = useSearchParams();
  const build = useWorkingBuild(params.get("buildId"));
  const navigate = useNavigate();
  const location = useLocation();
  const toast = useToast();
  const [picker, setPicker] = useState(null); // category đang chọn
  const [pendingReplace, setPendingReplace] = useState(null); // product mới chờ xác nhận
  const [guideOpen, setGuideOpen] = useState(false);
  const [budgetOpen, setBudgetOpen] = useState(false);
  const [editingName, setEditingName] = useState(false);
  const [nameDraft, setNameDraft] = useState("");

  useEffect(() => {
    if (!guideSeen()) setGuideOpen(true);
  }, []);

  if (build.isLoading) return <PageLoader label="Đang tải cấu hình..." />;

  const { slots, selected, errors, missingRequired } = build;
  const filled = slots.filter((s) => s.state !== "empty").length;
  const requiredTotal = slots.filter((s) => s.meta.required).length;
  const requiredFilled = slots.filter((s) => s.meta.required && s.state !== "empty").length;
  const pickerSlot = slots.find((s) => s.category === picker);
  const budgetLeft = build.targetBudget ? build.targetBudget - build.total : null;

  const choose = (product) => {
    const current = selected[product.category];
    const after = { ...selected, [product.category]: product };
    const breaks = current && Object.values(after).some((p) => p.category !== product.category && incompatibilityReason(p, after));
    if (breaks) {
      setPendingReplace(product);
      return;
    }
    build.select(product).then(() => toast.success(`Đã chọn ${product.name}`));
    setPicker(null);
  };

  const confirmReplace = async (keepOthers) => {
    const product = pendingReplace;
    setPendingReplace(null);
    setPicker(null);
    await build.select(product);
    if (!keepOthers) {
      const after = { ...selected, [product.category]: product };
      Object.values(after)
        .filter((p) => p.category !== product.category && incompatibilityReason(p, after))
        .forEach((p) => build.remove(p.category));
    }
    toast.success(`Đã thay bằng ${product.name}`);
  };

  const addToCart = async () => {
    if (build.isGuest) {
      navigate(`/login?redirect=${encodeURIComponent(location.pathname)}`);
      return;
    }
    await build.addToCart();
    toast.success("Đã thêm toàn bộ build vào giỏ", { action: { label: "Xem giỏ", to: "/cart" } });
  };

  const saveName = () => {
    if (nameDraft.trim()) build.rename(nameDraft.trim());
    setEditingName(false);
  };

  return (
    <div className={styles.page}>
      <div className={styles.head}>
        <div>
          {editingName ? (
            <input
              className={styles.nameInput}
              autoFocus
              value={nameDraft}
              onChange={(e) => setNameDraft(e.target.value)}
              onBlur={saveName}
              onKeyDown={(e) => e.key === "Enter" && saveName()}
            />
          ) : (
            <h1 className={styles.title}>
              {build.name}
              <button
                className={styles.iconBtn}
                onClick={() => {
                  setNameDraft(build.name);
                  setEditingName(true);
                }}
                aria-label="Đổi tên build"
              >
                <Icon name="pen" size={18} />
              </button>
            </h1>
          )}
          <p className="caption text-tertiary">
            {build.isGuest ? "Bản nháp trên thiết bị này · đăng nhập để lưu" : `Bản nháp · tự lưu ${build.updatedAt ? `lúc ${formatDateTime(build.updatedAt)}` : ""}`}
          </p>
        </div>
        <div className={styles.headActions}>
          <div className={styles.modeSwitch}>
            <NavLink to="/builder" end>
              Thủ công
            </NavLink>
            <NavLink to="/builder/ai">
              <Icon name="sparkle" size={14} /> Build with AI
            </NavLink>
          </div>
          <Button variant="ghost" icon="help" onClick={() => setGuideOpen(true)}>
            Hướng dẫn
          </Button>
        </div>
      </div>

      {/* Stepper chips */}
      <div className={styles.steps}>
        <div className={styles.chips}>
          {slots.map((s) => (
            <a key={s.category} href={`#slot-${s.category}`} className={`${styles.chip} ${styles[`chip_${s.state}`]}`}>
              <Icon name={STEP_ICON[s.state]} size={14} />
              {s.meta.short}
            </a>
          ))}
        </div>
        <span className="body-sm text-secondary">
          {requiredFilled}/{requiredTotal} linh kiện bắt buộc
          {missingRequired.length ? ` · còn thiếu ${missingRequired.map((s) => s.meta.short).join(", ")}` : " · đã đủ"}
        </span>
      </div>

      {filled === 0 && (
        <Alert tone="info" title="Bắt đầu từ CPU">
          CPU quyết định socket mainboard và loại RAM. Hoặc{" "}
          <Link to="/builder/ai" style={{ fontWeight: 600, color: "var(--color-action-primary)" }}>
            để AI gợi ý cấu hình
          </Link>{" "}
          theo ngân sách của bạn.
        </Alert>
      )}
      {build.canCheckout && !build.warnings.length && (
        <Alert tone="success" title="Cấu hình hợp lệ & đầy đủ">
          Tất cả linh kiện bắt buộc đã được chọn và tương thích với nhau. Bạn có thể thêm vào giỏ hoặc xem Build Review.
        </Alert>
      )}

      <div className={styles.layout}>
        <div className={styles.slots}>
          {slots.map((s) => (
            <BuilderSlot key={s.category} slot={s} onChoose={() => setPicker(s.category)} onRemove={() => build.remove(s.category)} />
          ))}
          <p className={styles.extras}>
            Thêm tùy chọn:
            {["Quạt case", "Màn hình", "Bàn phím/chuột", "Hệ điều hành"].map((x) => (
              <Link key={x} to={`/products?keyword=${encodeURIComponent(x.split("/")[0])}`}>
                + {x}
              </Link>
            ))}
          </p>
        </div>

        <BuildSummary build={build} onEditBudget={() => setBudgetOpen(true)}>
          <Button block size="lg" onClick={addToCart} disabled={!build.canCheckout} loading={build.addingToCart}>
            {build.isGuest ? "Đăng nhập để thêm vào giỏ" : "Thêm build vào giỏ"}
          </Button>
          {!build.canCheckout && Object.keys(selected).length > 0 && (
            <p className="caption" style={{ color: "var(--color-status-error)" }}>
              {errors.length ? "Sửa lỗi chặn" : ""}
              {errors.length && missingRequired.length ? " và " : ""}
              {missingRequired.length ? "chọn đủ linh kiện bắt buộc" : ""} để thêm vào giỏ.
            </p>
          )}
          <div className={styles.summaryActions}>
            <Button
              variant="secondary"
              block
              onClick={() =>
                build.isGuest ? navigate(`/login?redirect=${encodeURIComponent("/builder")}`) : toast.success("Build đã được lưu", { action: { label: "Xem", to: "/account/builds" } })
              }
            >
              Lưu build
            </Button>
            <Button variant="ghost" iconRight="chevronRight" disabled={!build.buildId || build.isGuest} onClick={() => navigate(`/builder/${build.buildId}/review`)}>
              Build Review
            </Button>
          </div>
          {Object.keys(selected).length > 0 && (
            <button className={styles.reset} onClick={build.startNew}>
              Bắt đầu build mới
            </button>
          )}
        </BuildSummary>
      </div>

      <ComponentSelector
        open={!!picker}
        category={picker}
        meta={pickerSlot?.meta}
        products={build.products}
        selected={selected}
        budgetLeft={budgetLeft}
        onClose={() => setPicker(null)}
        onChoose={choose}
      />
      <ReplaceModal
        open={!!pendingReplace}
        current={pendingReplace && selected[pendingReplace.category]}
        next={pendingReplace}
        selected={selected}
        meta={pickerSlot?.meta}
        onCancel={() => setPendingReplace(null)}
        onConfirm={confirmReplace}
      />
      <GuideModal open={guideOpen} onClose={() => setGuideOpen(false)} />
      {budgetOpen && <BudgetModal open value={build.targetBudget} onClose={() => setBudgetOpen(false)} onSave={build.setBudget} />}
    </div>
  );
}
