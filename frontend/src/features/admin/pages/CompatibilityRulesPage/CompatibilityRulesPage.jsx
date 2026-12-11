import { useMemo, useState } from "react";
import Button from "../../../../components/ui/Button/Button";
import Badge from "../../../../components/ui/Badge/Badge";
import Input, { Select } from "../../../../components/ui/Input/Input";
import Modal from "../../../../components/ui/Modal/Modal";
import { Alert, Card, EmptyState } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { AdminPageHeader } from "../../../../components/layout/AdminLayout/AdminLayout";
import { adminApi } from "../../../../api/adminApi";
import { useAdminMutation, useAllAdminProducts, useCompatibilityRules, useRuleSpecOptions } from "../../hooks/useAdmin";
import styles from "../../components/admin.module.css";

const TYPES = [
  { value: "MATCH", label: "Hai thông số phải giống nhau (MATCH)" },
  { value: "AT_LEAST", label: "Thông số trái ≥ thông số phải (AT_LEAST)" },
  { value: "POWER_BUDGET", label: "Công suất nguồn ≥ mức tiêu thụ ước tính (POWER_BUDGET)" },
];
const SEVERITIES = [
  { value: "WARNING", label: "Cảnh báo (WARNING)" },
  { value: "INFO", label: "Gợi ý (INFO)" },
];
const EXPECTED = [
  { value: "", label: "Không đặt kết quả mong đợi" },
  { value: "PASS", label: "PASS" },
  { value: "WARNING", label: "WARNING" },
  { value: "INFO", label: "INFO" },
  { value: "UNKNOWN", label: "UNKNOWN" },
  { value: "NOT_APPLICABLE", label: "Không áp dụng" },
];
const STATUS_TONE = { PASS: "success", WARNING: "warning", INFO: "info", UNKNOWN: "neutral", NOT_APPLICABLE: "neutral", ERROR: "error" };

const ref = (r) => (r ? `${r.category}.${r.spec}` : "?");

/** Mô tả dễ đọc của parameters, ví dụ "CPU.socket = MAINBOARD.socket". */
export function describeRule(p = {}) {
  switch (p.type) {
    case "MATCH":
      return `${ref(p.left)} = ${ref(p.right)}`;
    case "AT_LEAST":
      return `${ref(p.left)} ≥ ${ref(p.right)}`;
    case "POWER_BUDGET":
      return `${ref(p.supply)} ≥ (${(p.consumers || []).map(ref).join(" + ")} + ${p.baseW ?? 0}W) × ${p.margin ?? 1}`;
    default:
      return JSON.stringify(p);
  }
}

/** Các danh mục mà rule so sánh, dùng để dựng test case. */
function ruleCategories(req) {
  const sides = req.type === "POWER_BUDGET" ? [...(req.consumers || []), req.supply] : [req.left, req.right];
  return [...new Set(sides.filter((s) => s?.category).map((s) => s.category))];
}

const emptyForm = {
  name: "", type: "MATCH", label: "", severity: "WARNING", unit: "",
  left: { category: "", spec: "" }, right: { category: "", spec: "" },
  consumers: [{ category: "", spec: "" }], supply: { category: "", spec: "" }, baseW: "100", margin: "1.2",
};

function formFromRule(rule) {
  const p = rule.parameters || {};
  return {
    ...emptyForm,
    name: rule.name,
    type: p.type,
    label: p.label || "",
    severity: rule.severity === "INFO" ? "INFO" : "WARNING",
    unit: p.unit || "",
    left: p.left || emptyForm.left,
    right: p.right || emptyForm.right,
    consumers: p.consumers?.length ? p.consumers : emptyForm.consumers,
    supply: p.supply || emptyForm.supply,
    baseW: String(p.baseW ?? "100"),
    margin: String(p.margin ?? "1.2"),
  };
}

function requestFromForm(form, includeName) {
  const base = { severity: form.severity, type: form.type, label: form.label.trim() };
  if (includeName) base.name = form.name.trim();
  if (form.type === "POWER_BUDGET") {
    return {
      ...base,
      consumers: form.consumers.filter((c) => c.category && c.spec),
      supply: form.supply,
      baseW: Number(form.baseW || 0),
      margin: Number(form.margin || 1),
    };
  }
  return { ...base, unit: form.unit.trim() || null, left: form.left, right: form.right };
}

/** Chọn danh mục + thông số (thông số số cho AT_LEAST / POWER_BUDGET). */
function SpecPicker({ label, value, onChange, options, numericOnly }) {
  const category = options.find((o) => o.category === value.category);
  const specs = (category?.specs || []).filter((s) => !numericOnly || s.valueType === "NUMBER");
  return (
    <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 8 }}>
      <Select
        label={`${label}: danh mục`}
        value={value.category}
        placeholder="Chọn danh mục"
        options={options.map((o) => ({ value: o.category, label: `${o.category} – ${o.categoryName}` }))}
        onChange={(e) => onChange({ category: e.target.value, spec: "" })}
      />
      <Select
        label={`${label}: thông số`}
        value={value.spec}
        placeholder="Chọn thông số"
        options={specs.map((s) => ({ value: s.key, label: `${s.key}${s.unit ? ` (${s.unit})` : ""} · ${s.valueType}` }))}
        onChange={(e) => onChange({ ...value, spec: e.target.value })}
      />
    </div>
  );
}

function RuleForm({ form, setForm, options, creating }) {
  const set = (patch) => setForm((f) => ({ ...f, ...patch }));
  const numeric = form.type !== "MATCH";
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 12 }}>
      <Input
        label="Tên rule"
        value={form.name}
        disabled={!creating}
        hint={creating ? "Chữ in hoa, số và dấu _, ví dụ COOLER_CPU_SOCKET. Không đổi được sau khi tạo." : "Tên rule không đổi được."}
        onChange={(e) => set({ name: e.target.value.toUpperCase() })}
      />
      <Select label="Kiểu kiểm tra" value={form.type} options={TYPES} onChange={(e) => set({ type: e.target.value })} />
      <Input label="Nhãn hiển thị cho khách" value={form.label} maxLength={120} onChange={(e) => set({ label: e.target.value })} />
      <Select label="Mức độ" value={form.severity} options={SEVERITIES} onChange={(e) => set({ severity: e.target.value })} />
      {form.type === "POWER_BUDGET" ? (
        <>
          {form.consumers.map((c, i) => (
            <div key={i} style={{ display: "flex", gap: 8, alignItems: "flex-end" }}>
              <div style={{ flex: 1 }}>
                <SpecPicker
                  label={`Linh kiện tiêu thụ ${i + 1}`}
                  value={c}
                  options={options}
                  numericOnly
                  onChange={(v) => set({ consumers: form.consumers.map((x, j) => (j === i ? v : x)) })}
                />
              </div>
              {form.consumers.length > 1 && (
                <Button size="sm" variant="ghost" onClick={() => set({ consumers: form.consumers.filter((_, j) => j !== i) })}>
                  Bỏ
                </Button>
              )}
            </div>
          ))}
          {form.consumers.length < 6 && (
            <Button size="sm" variant="ghost" icon="plus" onClick={() => set({ consumers: [...form.consumers, { category: "", spec: "" }] })}>
              Thêm linh kiện tiêu thụ
            </Button>
          )}
          <SpecPicker label="Nguồn" value={form.supply} options={options} numericOnly onChange={(v) => set({ supply: v })} />
          <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 8 }}>
            <Input label="Công suất cộng thêm (W)" type="number" min={0} max={2000} value={form.baseW} onChange={(e) => set({ baseW: e.target.value })} />
            <Input label="Hệ số an toàn" type="number" step="0.05" min={0.1} max={3} value={form.margin} onChange={(e) => set({ margin: e.target.value })} />
          </div>
        </>
      ) : (
        <>
          <SpecPicker label="Vế trái" value={form.left} options={options} numericOnly={numeric} onChange={(v) => set({ left: v })} />
          <SpecPicker label="Vế phải" value={form.right} options={options} numericOnly={numeric} onChange={(v) => set({ right: v })} />
          {numeric && <Input label="Đơn vị hiển thị (tuỳ chọn)" value={form.unit} maxLength={10} onChange={(e) => set({ unit: e.target.value })} />}
        </>
      )}
      <p className="body-sm text-secondary">Xem trước: {describeRule(requestFromForm(form, false))}</p>
    </div>
  );
}

/** Chạy thử rule (đã lưu hoặc bản nháp) trên các test case; không lưu gì (UC-04 bước 6). */
function RuleTester({ ruleId, draft, categories, products }) {
  const blankCase = () => ({ picks: {}, expected: "" });
  const [cases, setCases] = useState([blankCase()]);
  const [result, setResult] = useState(null);
  const [error, setError] = useState(null);
  const [running, setRunning] = useState(false);

  const run = async () => {
    setRunning(true);
    setError(null);
    try {
      const body = {
        ...(ruleId ? { ruleId } : { rule: draft }),
        cases: cases.map((c) => ({ productIds: Object.values(c.picks).filter(Boolean), expected: c.expected || null })),
      };
      setResult(await adminApi.testCompatibilityRule(body));
    } catch (e) {
      setResult(null);
      setError(e.message);
    } finally {
      setRunning(false);
    }
  };

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 12 }}>
      {!categories.length && <Alert tone="warning">Chọn thông số cho rule trước khi chạy thử.</Alert>}
      {cases.map((c, i) => {
        const r = result?.cases?.[i];
        return (
          <Card key={i} padding="md">
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 8 }}>
              <strong>Test case {i + 1}</strong>
              {cases.length > 1 && (
                <Button size="sm" variant="ghost" onClick={() => { setCases(cases.filter((_, j) => j !== i)); setResult(null); }}>Bỏ</Button>
              )}
            </div>
            <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(200px, 1fr))", gap: 8 }}>
              {categories.map((cat) => (
                <Select
                  key={cat}
                  label={cat}
                  value={c.picks[cat] || ""}
                  placeholder="(không chọn)"
                  options={products.filter((p) => p.category === cat).map((p) => ({ value: p.id, label: p.name }))}
                  onChange={(e) => {
                    setCases(cases.map((x, j) => (j === i ? { ...x, picks: { ...x.picks, [cat]: e.target.value } } : x)));
                    setResult(null);
                  }}
                />
              ))}
              <Select
                label="Kết quả mong đợi"
                value={c.expected}
                options={EXPECTED}
                onChange={(e) => { setCases(cases.map((x, j) => (j === i ? { ...x, expected: e.target.value } : x))); setResult(null); }}
              />
            </div>
            {r && (
              <p className="body-sm" style={{ marginTop: 8 }}>
                <Badge status={STATUS_TONE[r.status] || "neutral"}>{r.status}</Badge>{" "}
                {r.passed === true && <Badge status="success">Đạt</Badge>}
                {r.passed === false && <Badge status="error">Không đạt</Badge>} {r.message}
              </p>
            )}
          </Card>
        );
      })}
      {error && <Alert tone="error">{error}</Alert>}
      {result && (
        <Alert tone={result.allPassed ? "success" : "error"}>
          {result.allPassed ? "Mọi test case đều đạt." : "Có test case không đạt: sửa rule trước khi bật."}
        </Alert>
      )}
      <div style={{ display: "flex", gap: 8 }}>
        <Button variant="secondary" icon="plus" disabled={cases.length >= 20} onClick={() => { setCases([...cases, blankCase()]); setResult(null); }}>
          Thêm test case
        </Button>
        <Button onClick={run} loading={running} disabled={!categories.length || cases.some((c) => !Object.values(c.picks).some(Boolean))}>
          Chạy thử
        </Button>
      </div>
    </div>
  );
}

/** ADM: Quy tắc tương thích (FR-30, UC-04). Rule không xoá, chỉ bật/tắt. */
export default function CompatibilityRulesPage() {
  const { data: rules = [], isLoading, error } = useCompatibilityRules();
  const { data: options = [] } = useRuleSpecOptions();
  const { data: productPage } = useAllAdminProducts();
  const products = useMemo(() => productPage?.items || [], [productPage]);
  const [editing, setEditing] = useState(null); // { id?, form }
  const [testing, setTesting] = useState(null); // rule
  const [tab, setTab] = useState("form");

  const save = useAdminMutation(
    ({ id, body }) => (id ? adminApi.updateCompatibilityRule(id, body) : adminApi.createCompatibilityRule(body)),
    "Đã lưu rule"
  );
  const toggle = useAdminMutation(({ id, active }) => adminApi.setCompatibilityRuleStatus(id, active), "Đã cập nhật trạng thái rule");

  if (isLoading) return <PageLoader />;

  const openEditor = (rule) => {
    setTab("form");
    setEditing(rule ? { id: rule.id, form: formFromRule(rule) } : { form: emptyForm });
  };
  const draft = editing ? requestFromForm(editing.form, !editing.id) : null;

  return (
    <>
      <AdminPageHeader
        title="Quy tắc tương thích"
        description="Rule được áp dụng ngay cho PC Builder, combo và AI Builder. Rule không xoá được, chỉ tắt."
        actions={<Button icon="plus" onClick={() => openEditor(null)}>Thêm rule</Button>}
      />
      {error || !rules.length ? (
        <Card>
          <EmptyState icon="link" title={error ? "Không tải được danh sách rule" : "Chưa có rule"} description={error?.message} />
        </Card>
      ) : (
        <div className={styles.tableWrap}>
          <table className={styles.table}>
            <thead>
              <tr>
                <th>Tên</th>
                <th>Nhãn</th>
                <th>Kiểm tra</th>
                <th>Mức độ</th>
                <th>Trạng thái</th>
                <th>Thao tác</th>
              </tr>
            </thead>
            <tbody>
              {rules.map((r) => (
                <tr key={r.id}>
                  <td className={styles.mono}>{r.name}</td>
                  <td>{r.parameters?.label}</td>
                  <td className={styles.mono}>{describeRule(r.parameters)}</td>
                  <td><Badge status={r.severity === "INFO" ? "info" : "warning"}>{r.severity}</Badge></td>
                  <td>{r.active ? <Badge status="success">Đang bật</Badge> : <Badge status="neutral">Đã tắt</Badge>}</td>
                  <td>
                    <Button size="sm" variant="ghost" onClick={() => openEditor(r)}>Sửa</Button>{" "}
                    <Button size="sm" variant="ghost" onClick={() => setTesting(r)}>Chạy thử</Button>{" "}
                    <Button size="sm" variant="ghost" loading={toggle.isPending && toggle.variables?.id === r.id}
                      onClick={() => toggle.mutate({ id: r.id, active: !r.active })}>
                      {r.active ? "Tắt" : "Bật"}
                    </Button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {editing && (
        <Modal
          open
          width={720}
          onClose={() => setEditing(null)}
          title={editing.id ? `Sửa rule ${editing.form.name}` : "Thêm rule tương thích"}
          footer={
            <>
              <Button variant="secondary" onClick={() => setEditing(null)}>Huỷ</Button>
              <Button loading={save.isPending} onClick={() => save.mutate({ id: editing.id, body: draft }, { onSuccess: () => setEditing(null) })}>
                Lưu rule
              </Button>
            </>
          }
        >
          <div style={{ display: "flex", gap: 8, marginBottom: 12 }}>
            <Button size="sm" variant={tab === "form" ? "primary" : "ghost"} onClick={() => setTab("form")}>Cấu hình</Button>
            <Button size="sm" variant={tab === "test" ? "primary" : "ghost"} onClick={() => setTab("test")}>Chạy thử bản nháp</Button>
          </div>
          {tab === "form" ? (
            <RuleForm form={editing.form} setForm={(fn) => setEditing((e) => ({ ...e, form: fn(e.form) }))} options={options} creating={!editing.id} />
          ) : (
            <RuleTester draft={draft} categories={ruleCategories(draft)} products={products} />
          )}
        </Modal>
      )}

      {testing && (
        <Modal open width={720} onClose={() => setTesting(null)} title={`Chạy thử ${testing.name}`}>
          <p className="body-sm text-secondary" style={{ marginBottom: 12 }}>{describeRule(testing.parameters)}</p>
          <RuleTester ruleId={testing.id} categories={ruleCategories(testing.parameters)} products={products} />
        </Modal>
      )}
    </>
  );
}
